package com.newgen.lending.console;

import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.Disbursement;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.LoanApplicationService;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;

import java.util.List;

public class DisbursementMenu {
    private final ConsoleHelper ui;
    private final AuthService authService;
    private final LoanApplicationService loanService;

    public DisbursementMenu(ConsoleHelper ui, AuthService authService, LoanApplicationService loanService) {
        this.ui = ui;
        this.authService = authService;
        this.loanService = loanService;
    }

    public void show() {
        ui.requireRole(authService, Role.DISBURSER);
        ui.printSubHeader("DISBURSEMENT QUEUE (APPROVED)");
        List<LoanApplication> queue = loanService.findByStatus(ApplicationStatus.APPROVED);
        ui.printApplications(queue);

        if (!ui.readYesNo("Proceed to disburse an application?")) return;
        long appId = ui.readLong("Enter Application ID: ");
        String ref = ui.readNonEmpty("Enter Unique Disbursement Reference (e.g. UTR20261216001): ");

        LoanApplication app = loanService.findById(appId)
                .orElseThrow(() -> new ValidationException("Application not found with ID: " + appId));
        Disbursement d = loanService.disburseApplication(
                appId, ref, authService.getCurrentUser().getUserCode());

        ui.printBanner("DISBURSEMENT CONFIRMATION");
        System.out.println("  Application Number : " + app.getApplicationNumber());
        System.out.println("  Customer Name      : " + app.getCustomerName());
        System.out.println("  Disbursed Amount   : " + CurrencyFormatter.formatInr(d.getAmount()));
        System.out.println("  Reference Number   : " + d.getReferenceNumber());
        System.out.println("  Disbursement Date  : " + DateTimeUtil.formatDateTime(d.getDisbursedAt()));
        System.out.println("  Current Stage      : CORE_BANKING_PUSH");
    }
}
