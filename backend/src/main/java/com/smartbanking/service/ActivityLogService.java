package com.smartbanking.service;

import com.smartbanking.entity.ActivityLog;
import com.smartbanking.entity.User;
import com.smartbanking.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    public void log(User user, String activity) {
        ActivityLog logEntry = new ActivityLog();
        logEntry.setUser(user);
        logEntry.setActivity(activity);
        activityLogRepository.save(logEntry);
    }
}
