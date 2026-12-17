package com.newgen.lending.service;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.dao.LoanApplicationDao;
import com.newgen.lending.dao.SystemAlertDao;
import com.newgen.lending.dao.UtilityRunDao;
import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.SystemAlert;
import com.newgen.lending.model.UtilityRun;
import com.newgen.lending.util.CsvExporter;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Monitors UNDER_REVIEW applications, raises idempotent REVIEW_OVERDUE alerts (>2 days),
 * and exports all pending reviews to CSV.
 */
public class OverdueReviewUtilityService {
    private static final String UTILITY_NAME = "OVERDUE_REVIEW_UTILITY";
    private static final String ALERT_TYPE = "REVIEW_OVERDUE";

    private final LoanApplicationDao appDao;
    private final SystemAlertDao alertDao;
    private final UtilityRunDao utilityRunDao;

    public OverdueReviewUtilityService(LoanApplicationDao appDao,
                                       SystemAlertDao alertDao,
                                       UtilityRunDao utilityRunDao) {
        this.appDao = appDao;
        this.alertDao = alertDao;
        this.utilityRunDao = utilityRunDao;
    }

    public synchronized String executeRun() {
        LocalDateTime startedAt = DateTimeUtil.currentBusinessTimestamp();
        LocalDate businessDate = startedAt.toLocalDate();
        int thresholdDays = AppConfig.getInstance().getOverdueDaysThreshold();

        UtilityRun run = new UtilityRun();
        run.setUtilityName(UTILITY_NAME);
        run.setStartedAt(startedAt);

        int processed = 0;
        int alertsCreated = 0;

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<LoanApplication> pendingApps = appDao.findByStatus(ApplicationStatus.UNDER_REVIEW);
                List<String[]> csvRows = new ArrayList<>();

                for (LoanApplication app : pendingApps) {
                    processed++;
                    long daysWaiting = 0;
                    if (app.getSubmittedAt() != null) {
                        daysWaiting = ChronoUnit.DAYS.between(app.getSubmittedAt().toLocalDate(), businessDate);
                    }
                    boolean isOverdue = daysWaiting > thresholdDays;

                    if (isOverdue) {
                        String msg = String.format("Application %s pending review for %d days (threshold: %d days).",
                                app.getApplicationNumber(), daysWaiting, thresholdDays);
                        boolean inserted = alertDao.insertIfNotExists(
                                conn, app.getApplicationId(), ALERT_TYPE, startedAt, msg);
                        if (inserted) {
                            alertsCreated++;
                        }
                    }

                    csvRows.add(new String[]{
                            app.getApplicationNumber(),
                            app.getCustomerName() != null ? app.getCustomerName() : String.valueOf(app.getCustomerId()),
                            app.getProduct().name(),
                            app.getBranchCode(),
                            CurrencyFormatter.format(app.getRequestedAmount()),
                            DateTimeUtil.formatDateTime(app.getSubmittedAt()),
                            String.valueOf(daysWaiting),
                            isOverdue ? "Yes" : "No"
                    });
                }

                conn.commit();

                String csvPath = CsvExporter.exportPendingReviews(businessDate, csvRows);

                run.setCompletedAt(DateTimeUtil.currentBusinessTimestamp());
                run.setResult("SUCCESS");
                run.setApplicationsProcessed(processed);
                run.setAlertsCreated(alertsCreated);
                utilityRunDao.insert(run);

                return String.format("Overdue Review Utility completed. Pending=%d, New Alerts=%d, CSV=%s",
                        processed, alertsCreated, csvPath);
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (Exception e) {
            run.setCompletedAt(DateTimeUtil.currentBusinessTimestamp());
            run.setResult("FAILED");
            run.setApplicationsProcessed(processed);
            run.setAlertsCreated(alertsCreated);
            run.setErrorMessage(e.getMessage());
            try {
                utilityRunDao.insert(run);
            } catch (Exception ignored) {
                // Avoid masking original error
            }
            return "Overdue Review Utility FAILED: " + e.getMessage();
        }
    }

    public List<SystemAlert> listAllAlerts() {
        return alertDao.findAll();
    }

    public List<UtilityRun> listRecentRuns(int limit) {
        return utilityRunDao.findRecent(limit);
    }
}
