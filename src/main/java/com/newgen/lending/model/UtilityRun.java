package com.newgen.lending.model;

import java.time.LocalDateTime;

public class UtilityRun {
    private long runId;
    private String utilityName;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private String result;
    private int applicationsProcessed;
    private int alertsCreated;
    private String errorMessage;

    public UtilityRun() {}

    public long getRunId() { return runId; }
    public void setRunId(long runId) { this.runId = runId; }

    public String getUtilityName() { return utilityName; }
    public void setUtilityName(String utilityName) { this.utilityName = utilityName; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public int getApplicationsProcessed() { return applicationsProcessed; }
    public void setApplicationsProcessed(int applicationsProcessed) { this.applicationsProcessed = applicationsProcessed; }

    public int getAlertsCreated() { return alertsCreated; }
    public void setAlertsCreated(int alertsCreated) { this.alertsCreated = alertsCreated; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
