package com.newgen.lending.console;

import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.LoanApplicationService;

import java.util.List;

public class CreditApprovalMenu {
    private final ConsoleHelper ui;
    private final AuthService authService;
    private final LoanApplicationService loanService;

    public CreditApprovalMenu(ConsoleHelper ui, AuthService authService, LoanApplicationService loanService) {
        this.ui = ui;
        this.authService = authService;
        this.loanService = loanService;
    }

    public void show() {
        ui.requireRole(authService, Role.CREDIT_APPROVER);
        ui.printSubHeader("CREDIT APPROVAL");
        List<LoanApplication> queue = loanService.findByStatus(ApplicationStatus.CREDIT_APPROVAL);
        ui.printApplications(queue);

        if (!ui.readYesNo("Proceed to credit-approve an application?")) return;
        long appId = ui.readLong("Enter Application ID: ");
        boolean approve = ui.readYesNo("Approve and generate Application Form? (N = Reject)");
        String remarks = approve
                ? ui.readOptional("Credit Approval Remarks (optional): ", "Credit Approved")
                : ui.readLine("Rejection Reason (MANDATORY): ");

        LoanApplication updated = loanService.performCreditApproval(
                appId, approve, remarks, authService.getCurrentUser().getUserCode());
        System.out.printf("  [OK] Application %s moved to %s.%n",
                updated.getApplicationNumber(), updated.getStatus());
        if (updated.getApplicationFormPath() != null) {
            System.out.println("  [DOC] Application Form generated at: " + updated.getApplicationFormPath());
        }
    }
}
