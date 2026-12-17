package com.newgen.lending.model;

import java.time.LocalDateTime;

public class SystemAlert {
    private long alertId;
    private long applicationId;
    private String alertType;
    private LocalDateTime createdAt;
    private String alertMessage;

    public SystemAlert() {}

    public long getAlertId() { return alertId; }
    public void setAlertId(long alertId) { this.alertId = alertId; }

    public long getApplicationId() { return applicationId; }
    public void setApplicationId(long applicationId) { this.applicationId = applicationId; }

    public String getAlertType() { return alertType; }
    public void setAlertType(String alertType) { this.alertType = alertType; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getAlertMessage() { return alertMessage; }
    public void setAlertMessage(String alertMessage) { this.alertMessage = alertMessage; }
}
