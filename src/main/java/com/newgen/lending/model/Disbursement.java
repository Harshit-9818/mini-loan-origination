package com.newgen.lending.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Disbursement {
    private long disbursementId;
    private long applicationId;
    private String referenceNumber;
    private BigDecimal amount;
    private LocalDateTime disbursedAt;
    private String disbursedBy;

    public Disbursement() {}

    public long getDisbursementId() { return disbursementId; }
    public void setDisbursementId(long disbursementId) { this.disbursementId = disbursementId; }

    public long getApplicationId() { return applicationId; }
    public void setApplicationId(long applicationId) { this.applicationId = applicationId; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDateTime getDisbursedAt() { return disbursedAt; }
    public void setDisbursedAt(LocalDateTime disbursedAt) { this.disbursedAt = disbursedAt; }

    public String getDisbursedBy() { return disbursedBy; }
    public void setDisbursedBy(String disbursedBy) { this.disbursedBy = disbursedBy; }
}
