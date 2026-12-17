package com.newgen.lending.console;

import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.LoanApplicationService;

import java.util.List;

public class ReviewMenu {
    private final ConsoleHelper ui;
    private final AuthService authService;
    private final LoanApplicationService loanService;

    public ReviewMenu(ConsoleHelper ui, AuthService authService, LoanApplicationService loanService) {
        this.ui = ui;
        this.authService = authService;
        this.loanService = loanService;
    }

    public void show() {
        ui.requireRole(authService, Role.REVIEWER);
        ui.printSubHeader("REVIEW");
        List<LoanApplication> queue = loanService.findByStatus(ApplicationStatus.UNDER_REVIEW);
        ui.printApplications(queue);

        if (!ui.readYesNo("Proceed to review an application?")) return;
        long appId = ui.readLong("Enter Application ID: ");
        boolean approve = ui.readYesNo("Approve and move to CREDIT_APPROVAL? (N = Reject)");
        String remarks = approve
                ? ui.readOptional("Approval Remarks (optional): ", "Recommended for Credit Approval")
                : ui.readLine("Rejection Reason (MANDATORY): ");

        LoanApplication updated = loanService.reviewApplication(
                appId, approve, remarks, authService.getCurrentUser().getUserCode());
        System.out.printf("  [OK] Application %s moved to %s.%n",
                updated.getApplicationNumber(), updated.getStatus());
    }
}
