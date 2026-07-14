package com.homiematch.service;

import com.homiematch.entity.ActivityLog;
import com.homiematch.entity.User;
import com.homiematch.repository.ActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Module 11 - Activity Logging. Records an audit trail of important system
 * events. Runs async so logging never slows down the request it's tracking.
 */
@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Async("taskExecutor")
    public void log(User actor, String eventType, String description) {
        ActivityLog entry = ActivityLog.builder()
                .actor(actor)
                .eventType(eventType)
                .description(description)
                .build();
        activityLogRepository.save(entry);
    }

    @Async("taskExecutor")
    public void logSystem(String eventType, String description) {
        log(null, eventType, description);
    }

    public Page<ActivityLog> recent(Pageable pageable) {
        return activityLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
