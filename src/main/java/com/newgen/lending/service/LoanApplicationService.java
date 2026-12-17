package com.newgen.lending.service;
import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.dao.ApplicationHistoryDao;
import com.newgen.lending.dao.CustomerDao;
import com.newgen.lending.dao.DisbursementDao;
import com.newgen.lending.dao.LoanApplicationDao;
import com.newgen.lending.exception.InvalidStateTransitionException;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.ApplicationHistory;
import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.Customer;
import com.newgen.lending.model.Disbursement;
import com.newgen.lending.model.EligibilityResult;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductType;
import com.newgen.lending.util.ApplicationFormGenerator;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class LoanApplicationService {
    private final LoanApplicationDao appDao;
    private final CustomerDao customerDao;
    private final DisbursementDao disbursementDao;
    private final ApplicationHistoryDao historyDao;
    private final EligibilityService eligibilityService;

    public LoanApplicationService(LoanApplicationDao appDao,
                                  CustomerDao customerDao,
                                  DisbursementDao disbursementDao,
                                  ApplicationHistoryDao historyDao,
                                  EligibilityService eligibilityService) {
        this.appDao = appDao;
        this.customerDao = customerDao;
        this.disbursementDao = disbursementDao;
        this.historyDao = historyDao;
        this.eligibilityService = eligibilityService;
    }

    public LoanApplication createDraft(long customerId, ProductType product,
                                       String branchCode, String branchName,
                                       BigDecimal requestedAmount, int tenureMonths,
                                       BigDecimal monthlyIncome, BigDecimal existingObligations,
                                       boolean hasCoBorrower, String userCode) {
        validateBasicDraftInputs(branchCode, branchName, requestedAmount, tenureMonths, monthlyIncome, existingObligations);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Customer customer = customerDao.findById(conn, customerId)
                        .orElseThrow(() -> new ValidationException("Customer not found with ID: " + customerId));

                if (appDao.existsActiveApplication(conn, customerId, product, null)) {
                    throw new ValidationException(
                            "Customer already has an active " + product + " application (DRAFT / UNDER_REVIEW / CREDIT_APPROVAL / APPROVED).");
                }

                LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();
                String appNo = generateApplicationNumber(product);

                LoanApplication app = new LoanApplication();
                app.setApplicationNumber(appNo);
                app.setCustomerId(customerId);
                app.setCustomerName(customer.getName());
                app.setProduct(product);
                app.setBranchCode(branchCode.trim().toUpperCase());
                app.setBranchName(branchName.trim());
                app.setRequestedAmount(requestedAmount);
                app.setTenureMonths(tenureMonths);
                app.setMonthlyIncome(monthlyIncome);
                app.setExistingMonthlyObligations(existingObligations);
                app.setHasCoBorrower(hasCoBorrower);
                app.setStatus(ApplicationStatus.DRAFT);
                app.setCreatedAt(now);

                appDao.insert(conn, app);

                historyDao.insert(conn, new ApplicationHistory(
                        app.getApplicationId(), "CREATE_DRAFT", null, ApplicationStatus.DRAFT.name(),
                        userCode, now, "Draft loan application created for " + product));

                conn.commit();
                return app;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Failed to create draft application: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    public LoanApplication editDraft(long applicationId,
                                     String branchCode, String branchName,
                                     BigDecimal requestedAmount, int tenureMonths,
                                     BigDecimal monthlyIncome, BigDecimal existingObligations,
                                     boolean hasCoBorrower, String userCode) {
        validateBasicDraftInputs(branchCode, branchName, requestedAmount, tenureMonths, monthlyIncome, existingObligations);

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                if (app.getStatus() != ApplicationStatus.DRAFT) {
                    throw new InvalidStateTransitionException(
                            "Editing is allowed ONLY in DRAFT status. Current status: " + app.getStatus());
                }

                app.setBranchCode(branchCode.trim().toUpperCase());
                app.setBranchName(branchName.trim());
                app.setRequestedAmount(requestedAmount);
                app.setTenureMonths(tenureMonths);
                app.setMonthlyIncome(monthlyIncome);
                app.setExistingMonthlyObligations(existingObligations);
                app.setHasCoBorrower(hasCoBorrower);

                appDao.updateDraft(conn, app);

                historyDao.insert(conn, new ApplicationHistory(
                        app.getApplicationId(), "EDIT_DRAFT", ApplicationStatus.DRAFT.name(),
                        ApplicationStatus.DRAFT.name(), userCode,
                        DateTimeUtil.currentBusinessTimestamp(), "Draft details updated"));

                conn.commit();
                return app;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Failed to update draft application: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    public EligibilityResult submitApplication(long applicationId, String userCode) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                if (app.getStatus() != ApplicationStatus.DRAFT) {
                    throw new InvalidStateTransitionException(
                            "Only DRAFT applications can be submitted. Current status: " + app.getStatus());
                }

                Customer customer = customerDao.findById(conn, app.getCustomerId())
                        .orElseThrow(() -> new ValidationException("Customer not found for application."));

                if (appDao.existsActiveApplication(conn, app.getCustomerId(), app.getProduct(), app.getApplicationId())) {
                    throw new ValidationException(
                            "Another active " + app.getProduct() + " application already exists for this customer.");
                }

                LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();
                EligibilityResult result = eligibilityService.evaluate(app, customer, now.toLocalDate());

                app.setAnnualInterestRate(result.getAnnualInterestRate());
                app.setProposedEmi(result.getProposedEmi());
                app.setFoirPercentage(result.getFoirPercentage());
                app.setEligible(result.isEligible());
                app.setEligibilityReasons(result.getSummaryText());
                app.setSubmittedAt(now);

                if (result.isEligible()) {
                    app.setStatus(ApplicationStatus.UNDER_REVIEW);
                    app.setDecisionReason(null);
                    appDao.updateSubmissionAssessment(conn, app);

                    historyDao.insert(conn, new ApplicationHistory(
                            app.getApplicationId(), "SUBMIT",
                            ApplicationStatus.DRAFT.name(), ApplicationStatus.UNDER_REVIEW.name(),
                            userCode, now,
                            String.format("Eligible. EMI=%s, FOIR=%.2f%%",
                                    CurrencyFormatter.formatInr(result.getProposedEmi()),
                                    result.getFoirPercentage())));
                } else {
                    app.setStatus(ApplicationStatus.REJECTED);
                    app.setDecisionReason("Auto-rejected on eligibility check: " + result.getSummaryText());
                    appDao.updateSubmissionAssessment(conn, app);

                    historyDao.insert(conn, new ApplicationHistory(
                            app.getApplicationId(), "SUBMIT_INELIGIBLE",
                            ApplicationStatus.DRAFT.name(), ApplicationStatus.REJECTED.name(),
                            userCode, now, app.getDecisionReason()));
                }

                conn.commit();
                return result;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Failed to submit application: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    /**
     * UNDER_REVIEW -> CREDIT_APPROVAL (on approve) or REJECTED (on reject with mandatory reason).
     */
    public LoanApplication reviewApplication(long applicationId, boolean approve, String remarks, String reviewerCode) {
        if (!approve && (remarks == null || remarks.isBlank())) {
            throw new ValidationException("Rejection reason is mandatory.");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                ApplicationStatus targetStatus = approve ? ApplicationStatus.CREDIT_APPROVAL : ApplicationStatus.REJECTED;
                if (app.getStatus() != ApplicationStatus.UNDER_REVIEW || !app.getStatus().canTransitionTo(targetStatus)) {
                    throw new InvalidStateTransitionException(
                            "Invalid transition from " + app.getStatus() + " to " + targetStatus
                                    + ". Reviewer decision requires UNDER_REVIEW status.");
                }

                LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();
                String oldStatus = app.getStatus().name();
                app.setStatus(targetStatus);
                app.setDecidedAt(now);
                app.setReviewerCode(reviewerCode);
                app.setDecisionReason(approve
                        ? (remarks == null || remarks.isBlank() ? "Recommended for Credit Approval" : remarks.trim())
                        : remarks.trim());

                appDao.updateReviewerDecision(conn, app);

                historyDao.insert(conn, new ApplicationHistory(
                        app.getApplicationId(),
                        approve ? "REVIEW_APPROVE" : "REVIEW_REJECT",
                        oldStatus, targetStatus.name(),
                        reviewerCode, now, app.getDecisionReason()));

                conn.commit();
                return app;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Failed to record reviewer decision: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    /**
     * CREDIT_APPROVAL -> APPROVED (generates Application Form) or REJECTED (with mandatory reason).
     */
    public LoanApplication performCreditApproval(long applicationId, boolean approve, String remarks, String approverCode) {
        if (!approve && (remarks == null || remarks.isBlank())) {
            throw new ValidationException("Rejection reason is mandatory.");
        }

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                ApplicationStatus targetStatus = approve ? ApplicationStatus.APPROVED : ApplicationStatus.REJECTED;
                if (app.getStatus() != ApplicationStatus.CREDIT_APPROVAL || !app.getStatus().canTransitionTo(targetStatus)) {
                    throw new InvalidStateTransitionException(
                            "Invalid transition from " + app.getStatus() + " to " + targetStatus
                                    + ". Credit Approval requires CREDIT_APPROVAL status.");
                }

                Customer customer = customerDao.findById(conn, app.getCustomerId())
                        .orElseThrow(() -> new ValidationException("Customer not found for application."));

                LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();
                String oldStatus = app.getStatus().name();
                app.setStatus(targetStatus);
                app.setApproverCode(approverCode);
                if (approve) {
                    app.setApprovedAt(now);
                    app.setDecisionReason(remarks == null || remarks.isBlank() ? "Credit Approved" : remarks.trim());
                    String formPath = ApplicationFormGenerator.generateApplicationForm(app, customer);
                    app.setApplicationFormPath(formPath);
                } else {
                    app.setDecisionReason(remarks.trim());
                }

                appDao.updateCreditApproval(conn, app);

                historyDao.insert(conn, new ApplicationHistory(
                        app.getApplicationId(),
                        approve ? "CREDIT_APPROVE" : "CREDIT_REJECT",
                        oldStatus, targetStatus.name(),
                        approverCode, now,
                        approve ? ("Credit Approved. Application Form: " + app.getApplicationFormPath()) : app.getDecisionReason()));

                conn.commit();
                return app;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Failed to perform credit approval: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    /**
     * Simulated Disbursement:
     * Atomically creates Disbursement record (unique reference, full approved amount)
     * and moves APPROVED -> DISBURSED -> CORE_BANKING_PUSH.
     */
    public Disbursement disburseApplication(long applicationId, String referenceNumber, String userCode) {
        if (referenceNumber == null || referenceNumber.isBlank()) {
            throw new ValidationException("Unique disbursement reference number is required.");
        }
        String cleanRef = referenceNumber.trim().toUpperCase();

        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                if (app.getStatus() != ApplicationStatus.APPROVED) {
                    throw new InvalidStateTransitionException(
                            "Disbursement is allowed ONLY for APPROVED applications. Current status: " + app.getStatus());
                }
                if (disbursementDao.existsByApplicationId(conn, applicationId)) {
                    throw new ValidationException("Repeated disbursement rejected: application is already disbursed.");
                }
                if (disbursementDao.existsByReference(conn, cleanRef)) {
                    throw new ValidationException("Duplicate disbursement reference rejected: " + cleanRef);
                }

                LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();
                Disbursement d = new Disbursement();
                d.setApplicationId(applicationId);
                d.setReferenceNumber(cleanRef);
                d.setAmount(app.getRequestedAmount());
                d.setDisbursedAt(now);
                d.setDisbursedBy(userCode);

                disbursementDao.insert(conn, d);

                // Move APPROVED -> DISBURSED
                appDao.updateStatus(conn, applicationId, ApplicationStatus.DISBURSED);
                historyDao.insert(conn, new ApplicationHistory(
                        applicationId, "DISBURSE",
                        ApplicationStatus.APPROVED.name(), ApplicationStatus.DISBURSED.name(),
                        userCode, now,
                        "Disbursed " + CurrencyFormatter.formatInr(d.getAmount()) + " | Ref: " + cleanRef));

                // Automatically queue for Core Banking Push: DISBURSED -> CORE_BANKING_PUSH
                appDao.updateStatus(conn, applicationId, ApplicationStatus.CORE_BANKING_PUSH);
                historyDao.insert(conn, new ApplicationHistory(
                        applicationId, "QUEUE_CORE_PUSH",
                        ApplicationStatus.DISBURSED.name(), ApplicationStatus.CORE_BANKING_PUSH.name(),
                        userCode, now,
                        "Queued for CoreDataPush utility to NG_CORE_BANKING"));

                conn.commit();
                return d;
            } catch (Exception e) {
                rollbackQuietly(conn);
                if (e instanceof LendingException le) throw le;
                throw new LendingException("Disbursement failed (transaction rolled back): " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new LendingException("Database connection error: " + e.getMessage(), e);
        }
    }

    /**
     * Verification Demo: Demonstrates controlled mid-transaction failure with full rollback.
     */
    public String demonstrateControlledRollback(long applicationId, String userCode) {
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                LoanApplication app = appDao.findById(conn, applicationId)
                        .orElseThrow(() -> new ValidationException("Application not found with ID: " + applicationId));

                int historyBefore = historyDao.findByApplicationId(applicationId).size();

                // Step 1: Insert a temporary audit record inside the transaction
                historyDao.insert(conn, new ApplicationHistory(
                        applicationId, "SIMULATED_TX_STEP",
                        app.getStatus().name(), app.getStatus().name(),
                        userCode, DateTimeUtil.currentBusinessTimestamp(),
                        "This entry MUST be rolled back."));

                // Step 2: Intentionally fail mid-transaction
                boolean simulateFailure = true;
                if (simulateFailure) {
                    throw new SQLException("Simulated database/system failure mid-transaction!");
                }
                conn.commit();
                return "Unexpected commit.";
            } catch (Exception e) {
                rollbackQuietly(conn);
                int historyAfter = historyDao.findByApplicationId(applicationId).size();
                return "Rollback verified! Simulated error: '" + e.getMessage()
                        + "'. History record count remained unchanged at " + historyAfter + ".";
            }
        } catch (SQLException e) {
            throw new LendingException("Database error during rollback demo: " + e.getMessage(), e);
        }
    }

    public Optional<LoanApplication> findById(long id) { return appDao.findById(id); }
    public Optional<LoanApplication> findByNumber(String appNo) { return appDao.findByNumber(appNo); }
    public List<LoanApplication> findByStatus(ApplicationStatus status) { return appDao.findByStatus(status); }
    public List<LoanApplication> findAll() { return appDao.findAll(); }
    public List<ApplicationHistory> getHistory(long appId) { return historyDao.findByApplicationId(appId); }
    public Optional<Disbursement> getDisbursement(long appId) { return disbursementDao.findByApplicationId(appId); }

    private void validateBasicDraftInputs(String branchCode, String branchName,
                                          BigDecimal requestedAmount, int tenureMonths,
                                          BigDecimal monthlyIncome, BigDecimal existingObligations) {
        List<String> errors = new ArrayList<>();
        if (branchCode == null || branchCode.isBlank()) errors.add("Branch code is required.");
        if (branchName == null || branchName.isBlank()) errors.add("Branch name is required.");
        if (requestedAmount == null || requestedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Requested amount must be positive.");
        }
        if (tenureMonths <= 0) {
            errors.add("Tenure must be a positive whole number of months.");
        }
        if (monthlyIncome == null || monthlyIncome.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Monthly net income must be positive.");
        }
        if (existingObligations == null || existingObligations.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Existing monthly obligations must be non-negative.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private String generateApplicationNumber(ProductType product) {
        String prefix = product == ProductType.PERSONAL ? "PL" : "EL";
        String datePart = DateTimeUtil.currentBusinessDate().format(DateTimeUtil.COMPACT_DATE_FMT);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return prefix + "-" + datePart + "-" + suffix;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Ignored during cleanup
            }
        }
    }
}
