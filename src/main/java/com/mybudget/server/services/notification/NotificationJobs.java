package com.mybudget.server.services.notification;

import com.mybudget.server.dto.project.ClientBalance;
import com.mybudget.server.modules.Schedule;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectClient;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.enums.ScheduleInterval;
import com.mybudget.server.modules.enums.TransactionType;
import com.mybudget.server.repositories.UserRepository;
import com.mybudget.server.services.project.ProjectService;
import com.mybudget.server.services.subscription.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Once a day: what is coming. The subscription ending (7, 3, 1 days before) or ended
// (the day after), the schedules that run tomorrow (not the daily ones), and the project
// clients who should pay tomorrow or did not pay yesterday.
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationJobs {
    private final NotificationService notificationService;
    private final SubscriptionService subscriptionService;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;
    private final ProjectService projectService;

    // 09:00 in the app's zone, after the schedules have run (08:00)
    @Scheduled(cron = "${app.notifications.cron:0 0 9 * * *}", zone = "${app.subscription.zone:Asia/Damascus}")
    public void daily() {
        LocalDate today = notificationService.today();
        try {
            subscriptions(today);
        } catch (Exception e) {
            log.error("Subscription reminders failed: {}", e.getMessage());
        }
        try {
            schedulesTomorrow(today);
        } catch (Exception e) {
            log.error("Schedule reminders failed: {}", e.getMessage());
        }
        try {
            clientsDue(today);
        } catch (Exception e) {
            log.error("Client payment reminders failed: {}", e.getMessage());
        }
    }

    // open projects with a client whose due date is tomorrow or was yesterday, who still owes
    void clientsDue(LocalDate today) {
        Query query = new Query(Criteria.where("status").ne(ProjectStatus.CLOSED)
                .and("clients.dueDate").gte(today.minusDays(1)).lte(today.plusDays(1)));
        for (Project project : mongoTemplate.find(query, Project.class)) {
            if (project.getUser() == null || project.getClients() == null) continue;
            Map<String, ClientBalance> balances = new HashMap<>();
            for (ProjectClient client : project.getClients()) {
                Optional<NotificationType> type = ClientReminders.typeFor(client.getDueDate(), today);
                if (type.isEmpty()) continue;
                if (balances.isEmpty()) {
                    projectService.clientBalances(project).forEach(b -> balances.put(b.id(), b));
                }
                ClientBalance balance = balances.get(client.getId());
                String owed = ClientReminders.owed(balance == null ? null : balance.amounts());
                if (owed.isEmpty()) continue; // paid already: nothing to remind
                Map<String, String> params = new HashMap<>();
                params.put("name", client.getName());
                params.put("project", project.getName());
                params.put("amount", owed);
                params.put("dueDate", client.getDueDate().toString());
                notificationService.notify(project.getUser(), type.get(), project.getId() + ":" + client.getId(),
                        params, "/user/projects/" + project.getId());
            }
        }
    }

    private void subscriptions(LocalDate today) {
        for (User user : userRepository.findAll()) {
            if (subscriptionService.isAdmin(user)) continue;
            LocalDate end = subscriptionService.endOf(user);
            Optional<NotificationType> type = Reminders.subscription(end, today);
            if (type.isEmpty()) continue;
            Map<String, String> params = new HashMap<>();
            params.put("endsAt", end.toString());
            if (type.get() == NotificationType.SUBSCRIPTION_ENDING) {
                params.put("days", String.valueOf(today.until(end).getDays()));
            }
            notificationService.notify(user, type.get(), end.toString(), params, "/user/subscription");
        }
    }

    private void schedulesTomorrow(LocalDate today) {
        LocalDateTime from = today.plusDays(1).atStartOfDay();
        LocalDateTime to = today.plusDays(2).atStartOfDay();
        Query query = new Query(Criteria.where("isActive").is(true).and("nextExecutionDate").gte(from).lt(to));
        List<Schedule> schedules = mongoTemplate.find(query, Schedule.class);
        for (Schedule s : schedules) {
            ScheduleInterval interval = first(s.getScheduleIntervals());
            TransactionType kind = first(s.getTransactionTypes());
            if (!Reminders.remindTomorrow(interval, kind)) continue;
            notificationService.notify(s.getUser(), NotificationType.SCHEDULE_TOMORROW, s.getId(),
                    ScheduleNotices.params(s), "/user/schedule");
        }
    }

    private static <T> T first(java.util.Set<T> set) {
        return set == null || set.isEmpty() ? null : set.iterator().next();
    }
}