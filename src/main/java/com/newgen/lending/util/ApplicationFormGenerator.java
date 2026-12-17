package com.newgen.lending.util;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.Customer;
import com.newgen.lending.model.LoanApplication;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Generates the official Application Form document upon Credit Approval.
 */
public final class ApplicationFormGenerator {
    private ApplicationFormGenerator() {}

    public static String generateApplicationForm(LoanApplication app, Customer customer) {
        try {
            Path dir = Path.of(AppConfig.getInstance().getFormsOutputDir());
            Files.createDirectories(dir);

            String fileName = "ApplicationForm_" + app.getApplicationNumber() + ".txt";
            Path filePath = dir.resolve(fileName);

            String line = "========================================================================";
            String sub  = "------------------------------------------------------------------------";

            String content = String.join(System.lineSeparator(),
                    line,
                    "                 NEWGEN MINI LOAN ORIGINATION SYSTEM                    ",
                    "                 OFFICIAL LOAN APPLICATION & APPROVAL FORM              ",
                    line,
                    String.format("Application Number : %s", app.getApplicationNumber()),
                    String.format("Generated On       : %s", DateTimeUtil.formatDateTime(DateTimeUtil.currentBusinessTimestamp())),
                    String.format("Current Status     : %s", app.getStatus()),
                    String.format("Branch             : %s - %s", app.getBranchCode(), app.getBranchName()),
                    sub,
                    "1. APPLICANT DETAILS",
                    sub,
                    String.format("Customer ID        : %d", customer.getCustomerId()),
                    String.format("Applicant Name     : %s", customer.getName()),
                    String.format("Date of Birth      : %s", DateTimeUtil.formatDate(customer.getDateOfBirth())),
                    String.format("Mobile Number      : %s", customer.getMobile()),
                    String.format("Address            : %s", customer.getAddress()),
                    String.format("KYC Details        : %s", customer.getKycDetails()),
                    sub,
                    "2. LOAN & FINANCIAL DETAILS",
                    sub,
                    String.format("Product            : %s", app.getProduct()),
                    String.format("Approved Amount    : %s", CurrencyFormatter.formatInr(app.getRequestedAmount())),
                    String.format("Approved Tenure    : %d months", app.getTenureMonths()),
                    String.format("Interest Rate (p.a): %s%%", app.getAnnualInterestRate()),
                    String.format("Proposed EMI       : %s", CurrencyFormatter.formatInr(app.getProposedEmi())),
                    String.format("Monthly Net Income : %s", CurrencyFormatter.formatInr(app.getMonthlyIncome())),
                    String.format("Monthly Obligations: %s", CurrencyFormatter.formatInr(app.getExistingMonthlyObligations())),
                    String.format("Calculated FOIR    : %s%%", app.getFoirPercentage()),
                    String.format("Co-Borrower        : %s", app.isHasCoBorrower() ? "Yes" : "No"),
                    sub,
                    "3. APPROVAL SIGN-OFF",
                    sub,
                    String.format("Submitted At       : %s", DateTimeUtil.formatDateTime(app.getSubmittedAt())),
                    String.format("Reviewed By        : %s (at %s)",
                            app.getReviewerCode() != null ? app.getReviewerCode() : "-",
                            DateTimeUtil.formatDateTime(app.getDecidedAt())),
                    String.format("Credit Approved By : %s (at %s)",
                            app.getApproverCode() != null ? app.getApproverCode() : "-",
                            DateTimeUtil.formatDateTime(app.getApprovedAt())),
                    String.format("Remarks            : %s",
                            app.getDecisionReason() != null ? app.getDecisionReason() : "Approved"),
                    line,
                    "  This is a system-generated document triggered upon Credit Approval.   ",
                    line
            );

            Files.writeString(filePath, content, StandardCharsets.UTF_8);
            return filePath.toString();
        } catch (IOException e) {
            throw new LendingException("Failed to generate Application Form document.", e);
        }
    }
}
