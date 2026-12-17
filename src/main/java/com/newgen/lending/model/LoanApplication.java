package com.newgen.lending.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class LoanApplication {
    private long applicationId;
    private String applicationNumber;
    private long customerId;
    private String customerName; // Transient display field for joins
    private ProductType product;
    private String branchCode;
    private String branchName;
    private BigDecimal requestedAmount;
    private int tenureMonths;
    private BigDecimal monthlyIncome;
    private BigDecimal existingMonthlyObligations;
    private boolean hasCoBorrower;
    private BigDecimal annualInterestRate;
    private BigDecimal proposedEmi;
    private BigDecimal foirPercentage;
    private Boolean eligible;
    private String eligibilityReasons;
    private ApplicationStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime submittedAt;
    private LocalDateTime decidedAt;
    private String reviewerCode;
    private String decisionReason;
    private LocalDateTime approvedAt;
    private String approverCode;
    private String applicationFormPath;

    public LoanApplication() {}

    public long getApplicationId() { return applicationId; }
    public void setApplicationId(long applicationId) { this.applicationId = applicationId; }

    public String getApplicationNumber() { return applicationNumber; }
    public void setApplicationNumber(String applicationNumber) { this.applicationNumber = applicationNumber; }

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public ProductType getProduct() { return product; }
    public void setProduct(ProductType product) { this.product = product; }

    public String getBranchCode() { return branchCode; }
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }

    public String getBranchName() { return branchName; }
    public void setBranchName(String branchName) { this.branchName = branchName; }

    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }

    public int getTenureMonths() { return tenureMonths; }
    public void setTenureMonths(int tenureMonths) { this.tenureMonths = tenureMonths; }

    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public void setMonthlyIncome(BigDecimal monthlyIncome) { this.monthlyIncome = monthlyIncome; }

    public BigDecimal getExistingMonthlyObligations() { return existingMonthlyObligations; }
    public void setExistingMonthlyObligations(BigDecimal existingMonthlyObligations) { this.existingMonthlyObligations = existingMonthlyObligations; }

    public boolean isHasCoBorrower() { return hasCoBorrower; }
    public void setHasCoBorrower(boolean hasCoBorrower) { this.hasCoBorrower = hasCoBorrower; }

    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public void setAnnualInterestRate(BigDecimal annualInterestRate) { this.annualInterestRate = annualInterestRate; }

    public BigDecimal getProposedEmi() { return proposedEmi; }
    public void setProposedEmi(BigDecimal proposedEmi) { this.proposedEmi = proposedEmi; }

    public BigDecimal getFoirPercentage() { return foirPercentage; }
    public void setFoirPercentage(BigDecimal foirPercentage) { this.foirPercentage = foirPercentage; }

    public Boolean getEligible() { return eligible; }
    public void setEligible(Boolean eligible) { this.eligible = eligible; }

    public String getEligibilityReasons() { return eligibilityReasons; }
    public void setEligibilityReasons(String eligibilityReasons) { this.eligibilityReasons = eligibilityReasons; }

    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }

    public String getReviewerCode() { return reviewerCode; }
    public void setReviewerCode(String reviewerCode) { this.reviewerCode = reviewerCode; }

    public String getDecisionReason() { return decisionReason; }
    public void setDecisionReason(String decisionReason) { this.decisionReason = decisionReason; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getApproverCode() { return approverCode; }
    public void setApproverCode(String approverCode) { this.approverCode = approverCode; }

    public String getApplicationFormPath() { return applicationFormPath; }
    public void setApplicationFormPath(String applicationFormPath) { this.applicationFormPath = applicationFormPath; }
}
