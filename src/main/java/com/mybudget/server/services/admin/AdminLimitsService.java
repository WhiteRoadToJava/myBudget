package com.mybudget.server.services.admin;

import com.mybudget.server.dto.admin.UserLimitsRequest;
import com.mybudget.server.dto.admin.UserLimitsResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.UserLimits;
import com.mybudget.server.repositories.AccountRepository;
import com.mybudget.server.repositories.CategoryRepository;
import com.mybudget.server.repositories.DebtRepository;
import com.mybudget.server.repositories.ProjectRepository;
import com.mybudget.server.repositories.ScheduleRepository;
import com.mybudget.server.repositories.UserRepository;
import com.mybudget.server.util.Quotas;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

// An admin gives one user other limits than the defaults (more accounts, more writes a day...).
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminLimitsService {
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final ScheduleRepository scheduleRepository;
    private final DebtRepository debtRepository;
    private final ProjectRepository projectRepository;
    private final UserWriteQuota userWriteQuota;

    public UserLimitsResponse get(String userId) {
        return responseOf(find(userId));
    }

    public UserLimitsResponse update(String userId, UserLimitsRequest request) {
        User user = find(userId);
        UserLimits limits = new UserLimits();
        limits.setAccounts(request.accounts());
        limits.setCategories(request.categories());
        limits.setSchedules(request.schedules());
        limits.setDebts(request.debts());
        limits.setProjects(request.projects());
        limits.setWritesPerDay(request.writesPerDay());
        boolean none = Stream.of(request.accounts(), request.categories(), request.schedules(),
                request.debts(), request.projects(), request.writesPerDay()).allMatch(v -> v == null);
        // no own value left: the user is back on the defaults
        user.setLimits(none ? null : limits);
        userRepository.save(user);
        userWriteQuota.forget(user.getUsername());
        log.info("Limits of user {} changed", user.getId());
        return responseOf(user);
    }

    private User find(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserLimitsResponse responseOf(User user) {
        UserLimits l = user.getLimits();
        Map<String, Integer> own = new LinkedHashMap<>();
        own.put("accounts", l == null ? null : l.getAccounts());
        own.put("categories", l == null ? null : l.getCategories());
        own.put("schedules", l == null ? null : l.getSchedules());
        own.put("debts", l == null ? null : l.getDebts());
        own.put("projects", l == null ? null : l.getProjects());
        own.put("writesPerDay", l == null ? null : l.getWritesPerDay());

        Map<String, Integer> max = new LinkedHashMap<>();
        Quotas.DEFAULTS.keySet().forEach(what -> max.put(what, Quotas.max(user, what)));

        Map<String, Long> used = new LinkedHashMap<>();
        used.put("accounts", accountRepository.countByUser(user));
        used.put("categories", categoryRepository.countByUser(user));
        used.put("schedules", scheduleRepository.countByUser(user));
        used.put("debts", debtRepository.countByUser(user));
        used.put("projects", projectRepository.countByUser(user));

        return new UserLimitsResponse(user.getId(), new LinkedHashMap<>(Quotas.DEFAULTS), own, max, used);
    }
}