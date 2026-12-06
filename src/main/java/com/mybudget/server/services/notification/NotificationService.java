package com.mybudget.server.services.notification;

import com.mybudget.server.dto.notification.NotificationResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.Notification;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.repositories.NotificationRepository;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    public static final int MAX_LIST = 50;

    private final NotificationRepository notificationRepository;
    private final MongoTemplate mongoTemplate;
    private final UserUtils userUtils;
    private final PushService pushService;

    @Value("${app.subscription.zone:Asia/Damascus}")
    private String zone;

    // ---------- making notifications ----------

    // Tells the user something. The same type and subject once a day at most.
    // Never throws: a notification must not stop the work that made it.
    public void notify(User user, NotificationType type, String subject, Map<String, String> params, String link) {
        if (user == null || user.getId() == null) return;
        try {
            Notification n = new Notification();
            n.setUserId(user.getId());
            n.setType(type);
            n.setParams(params == null ? Map.of() : params);
            n.setLink(link);
            n.setKey(Reminders.key(user.getId(), type, subject, today()));
            n.setCreatedAt(Instant.now());
            notificationRepository.insert(n);
            // and on the phone, for the devices that turned it on (in the background)
            pushService.send(user, n);
        } catch (DuplicateKeyException e) {
            // already told today
        } catch (Exception e) {
            log.warn("Could not save notification {} for user {}: {}", type, user.getId(), e.getMessage());
        }
    }

    public LocalDate today() {
        return LocalDate.now(ZoneId.of(zone));
    }

    // ---------- the user's list ----------

    // newest first
    public List<NotificationResponse> list(int limit) {
        User user = userUtils.getCurrentAuthenticatedUser();
        int size = Math.max(1, Math.min(limit, MAX_LIST));
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, size))
                .stream().map(NotificationService::toResponse).toList();
    }

    public long unreadCount() {
        return notificationRepository.countByUserIdAndReadFalse(userUtils.getCurrentAuthenticatedUser().getId());
    }

    public void markRead(String id) {
        Notification n = owned(id);
        if (!n.isRead()) {
            n.setRead(true);
            notificationRepository.save(n);
        }
    }

    public void markAllRead() {
        String userId = userUtils.getCurrentAuthenticatedUser().getId();
        mongoTemplate.updateMulti(new Query(Criteria.where("userId").is(userId).and("read").is(false)),
                new Update().set("read", true), Notification.class);
    }

    public void delete(String id) {
        notificationRepository.delete(owned(id));
    }

    private Notification owned(String id) {
        String userId = userUtils.getCurrentAuthenticatedUser().getId();
        return notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
    }

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType() == null ? null : n.getType().name(),
                n.getParams(), n.getLink(), n.isRead(), n.getCreatedAt());
    }
}