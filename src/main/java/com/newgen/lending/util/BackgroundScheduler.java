package com.newgen.lending.util;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.service.CoreDataPushUtilityService;
import com.newgen.lending.service.OverdueReviewUtilityService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Manages background scheduled tasks using Java's ScheduledExecutorService:
 * 1) OverdueReviewUtility: runs daily at a configurable time of day.
 * 2) CoreDataPushUtility: runs continuously at a configurable fixed interval.
 */
public class BackgroundScheduler {
    private final ScheduledExecutorService scheduler;
    private final OverdueReviewUtilityService overdueService;
    private final CoreDataPushUtilityService corePushService;

    public BackgroundScheduler(OverdueReviewUtilityService overdueService,
                               CoreDataPushUtilityService corePushService) {
        this.overdueService = overdueService;
        this.corePushService = corePushService;
        this.scheduler = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            t.setName("Lending-Background-Worker");
            return t;
        });
    }

    public void start() {
        AppConfig config = AppConfig.getInstance();

        // 1. Schedule daily Overdue Review Utility at configured time
        long initialDelaySeconds = computeInitialDelaySeconds(config.getOverdueDailyTime());
        long oneDaySeconds = TimeUnit.DAYS.toSeconds(1);
        scheduler.scheduleAtFixedRate(
                () -> {
                    try {
                        overdueService.executeRun();
                    } catch (Exception ignored) {
                        // Errors are logged inside utility_run table
                    }
                },
                initialDelaySeconds,
                oneDaySeconds,
                TimeUnit.SECONDS
        );

        // 2. Schedule continuous CoreDataPush Utility
        int intervalSeconds = Math.max(5, config.getCoreDataPushIntervalSeconds());
        scheduler.scheduleWithFixedDelay(
                () -> {
                    try {
                        corePushService.executeRun(false);
                    } catch (Exception ignored) {
                        // Errors are logged inside utility_run table
                    }
                },
                intervalSeconds,
                intervalSeconds,
                TimeUnit.SECONDS
        );
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }

    private long computeInitialDelaySeconds(LocalTime targetTime) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRun = now.with(targetTime);
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1);
        }
        return Duration.between(now, nextRun).getSeconds();
    }
}
