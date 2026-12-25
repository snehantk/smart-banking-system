package com.smartbanking.service;

import com.smartbanking.entity.ActivityLog;
import com.smartbanking.entity.User;
import com.smartbanking.repository.ActivityLogRepository;
import com.smartbanking.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ActivityLogService {

    private static final Logger log = LoggerFactory.getLogger(ActivityLogService.class);

    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;
    private final ExecutorService asyncExecutor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "activity-log-worker");
        t.setDaemon(true);
        return t;
    });

    public ActivityLogService(ActivityLogRepository activityLogRepository, UserRepository userRepository) {
        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
    }

    public void log(User user, String activity) {
        ActivityLog logEntry = new ActivityLog();
        logEntry.setUser(user);
        logEntry.setActivity(activity);
        activityLogRepository.save(logEntry);
    }

    public void logAsync(Long userId, String activity) {
        if (userId == null) {
            return;
        }
        asyncExecutor.execute(() -> {
            try {
                ActivityLog logEntry = new ActivityLog();
                logEntry.setUser(userRepository.getReferenceById(userId));
                logEntry.setActivity(activity);
                activityLogRepository.save(logEntry);
            } catch (Exception ex) {
                log.debug("Failed to persist async activity log for user {}: {}", userId, ex.getMessage());
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        asyncExecutor.shutdown();
    }
}
