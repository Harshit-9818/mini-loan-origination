package com.newgen.lending.console;

import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.ApplicationHistory;
import com.newgen.lending.model.Disbursement;
import com.newgen.lending.model.EligibilityResult;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductType;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.LoanApplicationService;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoanCaptureMenu {
    private record MenuOption(String label, Runnable action) {}

    private final ConsoleHelper ui;
    private final AuthService authService;
    private final LoanApplicationService loanService;

    public LoanCaptureMenu(ConsoleHelper ui, AuthService authService, LoanApplicationService loanService) {
        this.ui = ui;
        this.authService = authService;
        this.loanService = loanService;
    }

    public void show() {
        ui.printSubHeader("LOAN APPLICATION CAPTURE");
        List<MenuOption> options = new ArrayList<>();

        if (authService.hasRole(Role.OFFICER)) {
            options.add(new MenuOption("Create New DRAFT Loan Application", this::createDraft));
            options.add(new MenuOption("Edit Existing DRAFT Application", this::editDraft));
            options.add(new MenuOption("Submit DRAFT Application", this::submitDraft));
        }
        options.add(new MenuOption("View Application Details & Audit History", this::viewApplicationDetails));
        options.add(new MenuOption("List All Applications", () -> ui.printApplications(loanService.findAll())));

        for (int i = 0; i < options.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, options.get(i).label());
        }
        System.out.println("  0. Back");

        int ch = ui.readInt("Choose: ");
        if (ch == 0) return;
        if (ch < 1 || ch > options.size()) {
            System.out.println("  [!] Invalid option.");
            return;
        }
        options.get(ch - 1).action().run();
    }

    private void createDraft() {
        ui.requireRole(authService, Role.OFFICER);
        long customerId = ui.readLong("Customer ID: ");
        ProductType product = ui.readProductType();
        String branchCode = ui.readNonEmpty("Branch Code (e.g. DEL01): ");
        String branchName = ui.readNonEmpty("Branch Name (e.g. Delhi Main): ");
        BigDecimal amount = ui.readBigDecimal("Requested Amount (INR): ");
        int tenure = ui.readInt("Tenure (months): ");
        BigDecimal income = ui.readBigDecimal("Monthly Net Income (INR): ");
        BigDecimal obligations = ui.readBigDecimal("Existing Monthly Obligations (INR): ");
        boolean coBorrower = ui.readYesNo("Has Co-Borrower?");

        LoanApplication app = loanService.createDraft(
                customerId, product, branchCode, branchName,
                amount, tenure, income, obligations, coBorrower,
                authService.getCurrentUser().getUserCode());
        System.out.printf("  [OK] DRAFT created! ID=%d | Application No=%s%n",
                app.getApplicationId(), app.getApplicationNumber());
    }

    private void editDraft() {
        ui.requireRole(authService, Role.OFFICER);
        long appId = ui.readLong("Enter DRAFT Application ID to Edit: ");
        String branchCode = ui.readNonEmpty("Branch Code: ");
        String branchName = ui.readNonEmpty("Branch Name: ");
        BigDecimal amount = ui.readBigDecimal("Requested Amount (INR): ");
        int tenure = ui.readInt("Tenure (months): ");
        BigDecimal income = ui.readBigDecimal("Monthly Net Income (INR): ");
        BigDecimal obligations = ui.readBigDecimal("Existing Monthly Obligations (INR): ");
        boolean coBorrower = ui.readYesNo("Has Co-Borrower?");

        LoanApplication updated = loanService.editDraft(
                appId, branchCode, branchName, amount, tenure, income, obligations,
                coBorrower, authService.getCurrentUser().getUserCode());
        System.out.println("  [OK] DRAFT updated: " + updated.getApplicationNumber());
    }

    private void submitDraft() {
        ui.requireRole(authService, Role.OFFICER);
        long appId = ui.readLong("Enter DRAFT Application ID to Submit: ");
        EligibilityResult res = loanService.submitApplication(
                appId, authService.getCurrentUser().getUserCode());

        System.out.println("--- ELIGIBILITY ASSESSMENT RESULT ---");
        System.out.println("  Interest Rate : " + res.getAnnualInterestRate() + "% p.a.");
        System.out.println("  Proposed EMI  : " + CurrencyFormatter.formatInr(res.getProposedEmi()));
        System.out.println("  FOIR          : " + res.getFoirPercentage() + "%");
        if (res.isEligible()) {
            System.out.println("  Outcome       : ELIGIBLE -> Moved to UNDER_REVIEW");
        } else {
            System.out.println("  Outcome       : INELIGIBLE -> Moved to REJECTED");
            System.out.println("  Failed Rules  :");
            for (String rule : res.getFailedRules()) {
                System.out.println("    * " + rule);
            }
        }
    }

    private void viewApplicationDetails() {
        long appId = ui.readLong("Enter Application ID: ");
        LoanApplication app = loanService.findById(appId)
                .orElseThrow(() -> new ValidationException("Application not found with ID: " + appId));

        ui.printSubHeader("APPLICATION DETAILS: " + app.getApplicationNumber());
        System.out.println("  Application ID   : " + app.getApplicationId());
        System.out.println("  Customer         : " + app.getCustomerName() + " (ID: " + app.getCustomerId() + ")");
        System.out.println("  Product / Branch : " + app.getProduct() + " | " + app.getBranchCode() + " - " + app.getBranchName());
        System.out.println("  Status           : " + app.getStatus());
        System.out.println("  Requested Amount : " + CurrencyFormatter.formatInr(app.getRequestedAmount()));
        System.out.println("  Tenure           : " + app.getTenureMonths() + " months");
        System.out.println("  Monthly Income   : " + CurrencyFormatter.formatInr(app.getMonthlyIncome()));
        System.out.println("  Obligations      : " + CurrencyFormatter.formatInr(app.getExistingMonthlyObligations()));
        System.out.println("  Co-Borrower      : " + (app.isHasCoBorrower() ? "Yes" : "No"));
        System.out.println("  Interest Rate    : " + (app.getAnnualInterestRate() != null ? app.getAnnualInterestRate() + "%" : "-"));
        System.out.println("  Proposed EMI     : " + (app.getProposedEmi() != null ? CurrencyFormatter.formatInr(app.getProposedEmi()) : "-"));
        System.out.println("  FOIR             : " + (app.getFoirPercentage() != null ? app.getFoirPercentage() + "%" : "-"));
        System.out.println("  Eligible         : " + (app.getEligible() != null ? (app.getEligible() ? "YES" : "NO") : "Not Evaluated"));
        if (app.getEligibilityReasons() != null) {
            System.out.println("  Eligibility Notes: " + app.getEligibilityReasons());
        }
        if (app.getDecisionReason() != null) {
            System.out.println("  Decision Reason  : " + app.getDecisionReason());
        }
        if (app.getApplicationFormPath() != null) {
            System.out.println("  Application Form : " + app.getApplicationFormPath());
        }

        Optional<Disbursement> disbOpt = loanService.getDisbursement(appId);
        disbOpt.ifPresent(d -> {
            System.out.println("  --- Disbursement Info ---");
            System.out.println("  Reference No     : " + d.getReferenceNumber());
            System.out.println("  Disbursed Amount : " + CurrencyFormatter.formatInr(d.getAmount()));
            System.out.println("  Disbursed At     : " + DateTimeUtil.formatDateTime(d.getDisbursedAt()));
        });

        ui.printSubHeader("AUDIT HISTORY");
        List<ApplicationHistory> hist = loanService.getHistory(appId);
        String[] headers = {"Action", "Old Status", "New Status", "By", "Timestamp", "Remarks"};
        List<String[]> rows = new ArrayList<>();
        for (ApplicationHistory h : hist) {
            rows.add(new String[]{
                    h.getAction(),
                    h.getOldStatus() != null ? h.getOldStatus() : "-",
                    h.getNewStatus(),
                    h.getPerformedBy(),
                    DateTimeUtil.formatDateTime(h.getPerformedAt()),
                    h.getRemarks() != null ? h.getRemarks() : ""
            });
        }
        ui.printTable(headers, rows);
    }
}
