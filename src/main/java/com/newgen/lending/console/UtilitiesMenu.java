package com.newgen.lending.console;

import com.newgen.lending.model.CoreBankingRecord;
import com.newgen.lending.model.Role;
import com.newgen.lending.model.SystemAlert;
import com.newgen.lending.model.UtilityRun;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.CoreDataPushUtilityService;
import com.newgen.lending.service.OverdueReviewUtilityService;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;

import java.util.ArrayList;
import java.util.List;

public class UtilitiesMenu {
    private record MenuOption(String label, Runnable action) {}

    private final ConsoleHelper ui;
    private final AuthService authService;
    private final OverdueReviewUtilityService overdueUtility;
    private final CoreDataPushUtilityService corePushUtility;

    public UtilitiesMenu(ConsoleHelper ui,
                         AuthService authService,
                         OverdueReviewUtilityService overdueUtility,
                         CoreDataPushUtilityService corePushUtility) {
        this.ui = ui;
        this.authService = authService;
        this.overdueUtility = overdueUtility;
        this.corePushUtility = corePushUtility;
    }

    public void show() {
        ui.printSubHeader("BACKGROUND UTILITIES & CORE BANKING");
        List<MenuOption> options = new ArrayList<>();

        if (authService.hasRole(Role.ADMIN)) {
            options.add(new MenuOption(
                    "Run Overdue Review Utility",
                    () -> System.out.println("  [UTILITY] " + overdueUtility.executeRun())));
            options.add(new MenuOption(
                    "Run CoreDataPush Utility",
                    () -> System.out.println("  [UTILITY] " + corePushUtility.executeRun(true))));
        }
        options.add(new MenuOption("View System Alerts", this::showAlerts));
        options.add(new MenuOption("View Utility Execution History", this::showUtilityRuns));
        options.add(new MenuOption("View Core Banking Records", this::showCoreBankingRecords));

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

    private void showAlerts() {
        List<SystemAlert> alerts = overdueUtility.listAllAlerts();
        List<String[]> rows = new ArrayList<>();
        for (SystemAlert a : alerts) {
            rows.add(new String[]{
                    String.valueOf(a.getAlertId()),
                    String.valueOf(a.getApplicationId()),
                    a.getAlertType(),
                    DateTimeUtil.formatDateTime(a.getCreatedAt()),
                    a.getAlertMessage()
            });
        }
        ui.printTable(new String[]{"Alert ID", "App ID", "Type", "Created At", "Message"}, rows);
    }

    private void showUtilityRuns() {
        List<UtilityRun> runs = overdueUtility.listRecentRuns(15);
        List<String[]> rows = new ArrayList<>();
        for (UtilityRun r : runs) {
            rows.add(new String[]{
                    String.valueOf(r.getRunId()),
                    r.getUtilityName(),
                    DateTimeUtil.formatDateTime(r.getStartedAt()),
                    r.getResult(),
                    String.valueOf(r.getApplicationsProcessed()),
                    String.valueOf(r.getAlertsCreated())
            });
        }
        ui.printTable(new String[]{"Run ID", "Utility", "Started At", "Result", "Processed", "Alerts"}, rows);
    }

    private void showCoreBankingRecords() {
        List<CoreBankingRecord> recs = corePushUtility.listCoreBankingRecords();
        List<String[]> rows = new ArrayList<>();
        for (CoreBankingRecord r : recs) {
            rows.add(new String[]{
                    String.valueOf(r.getCoreId()),
                    String.valueOf(r.getCustomerId()),
                    String.valueOf(r.getApplicationId()),
                    r.getCustomerName(),
                    r.getKycDetails(),
                    CurrencyFormatter.format(r.getApprovedAmount()),
                    CurrencyFormatter.format(r.getDisbursedAmount()),
                    DateTimeUtil.formatDateTime(r.getDisbursedDate())
            });
        }
        ui.printTable(new String[]{"CoreID", "CustID", "AppID", "Name", "KYC", "Approved", "Disbursed", "Disbursed Date"}, rows);
    }
}
