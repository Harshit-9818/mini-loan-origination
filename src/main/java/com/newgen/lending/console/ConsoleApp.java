package com.newgen.lending.console;

import com.newgen.lending.exception.LendingException;
import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.Role;
import com.newgen.lending.model.User;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.CoreDataPushUtilityService;
import com.newgen.lending.service.CustomerService;
import com.newgen.lending.service.LoanApplicationService;
import com.newgen.lending.service.OverdueReviewUtilityService;
import com.newgen.lending.service.ReportService;
import com.newgen.lending.util.DateTimeUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {
    private record MenuOption(String label, Runnable action) {}

    private final ConsoleHelper ui;
    private final AuthService authService;

    private final CustomerMenu customerMenu;
    private final LoanCaptureMenu loanCaptureMenu;
    private final ReviewMenu reviewMenu;
    private final CreditApprovalMenu creditApprovalMenu;
    private final DisbursementMenu disbursementMenu;
    private final ReportsMenu reportsMenu;
    private final UtilitiesMenu utilitiesMenu;
    private final AdminMenu adminMenu;

    public ConsoleApp(AuthService authService,
                      CustomerService customerService,
                      LoanApplicationService loanService,
                      ReportService reportService,
                      OverdueReviewUtilityService overdueUtility,
                      CoreDataPushUtilityService corePushUtility) {
        this.ui = new ConsoleHelper(new Scanner(System.in));
        this.authService = authService;

        this.customerMenu = new CustomerMenu(ui, authService, customerService);
        this.loanCaptureMenu = new LoanCaptureMenu(ui, authService, loanService);
        this.reviewMenu = new ReviewMenu(ui, authService, loanService);
        this.creditApprovalMenu = new CreditApprovalMenu(ui, authService, loanService);
        this.disbursementMenu = new DisbursementMenu(ui, authService, loanService);
        this.reportsMenu = new ReportsMenu(ui, reportService);
        this.utilitiesMenu = new UtilitiesMenu(ui, authService, overdueUtility, corePushUtility);
        this.adminMenu = new AdminMenu(ui, authService, loanService);
    }

    public void start() {
        ui.printBanner("NEWGEN MINI LOAN ORIGINATION APPLICATION");
        System.out.println("  Business Date : " + DateTimeUtil.formatDate(DateTimeUtil.currentBusinessDate()));
//        System.out.println("  Default Logins: admin/admin123 | officer/officer123 | reviewer/reviewer123");
//        System.out.println("                  approver/approver123 | disburser/disburser123");

        boolean running = true;
        while (running) {
            if (!authService.isLoggedIn()) {
                running = handleLoginMenu();
            } else {
                running = handleMainMenu();
            }
        }
        System.out.println("Thank you for using our Application, Goodbye!");
    }

    private boolean handleLoginMenu() {
        ui.printSubHeader("LOGIN");
        System.out.println("  1. Sign In");
        System.out.println("  0. Exit Application");
        int choice = ui.readInt("Select option: ");
        if (choice == 0) {
            return false;
        }
        if (choice == 1) {
            String username = ui.readNonEmpty("Username: ");
            String password = ui.readNonEmpty("Password: ");
            try {
                User user = authService.login(username, password);
                System.out.printf("  [OK] Welcome, %s (%s | Code: %s)%n",
                        user.getFullName(), user.getRole(), user.getUserCode());
            } catch (LendingException e) {
                System.out.println("  [ERROR] " + e.getMessage());
            }
        } else {
            System.out.println("  [!] Invalid option.");
        }
        return true;
    }

    private boolean handleMainMenu() {
        User current = authService.getCurrentUser();
        ui.printBanner(String.format("MAIN MENU | User: %s (%s) | Business Date: %s",
                current.getUserCode(), current.getRole(),
                DateTimeUtil.formatDate(DateTimeUtil.currentBusinessDate())));

        List<MenuOption> options = buildAllowedMainMenuOptions();
        for (int i = 0; i < options.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, options.get(i).label());
        }
        int logoutOption = options.size() + 1;
        System.out.printf("  %d. Logout / Switch User%n", logoutOption);
        System.out.println("  0. Exit Application");

        int choice = ui.readInt("Select option: ");
        if (choice == 0) {
            authService.logout();
            return false;
        }
        if (choice == logoutOption) {
            authService.logout();
            System.out.println("  [OK] Logged out successfully.");
            return true;
        }
        if (choice < 1 || choice > options.size()) {
            System.out.println("  [!] Invalid option.");
            return true;
        }

        try {
            options.get(choice - 1).action().run();
        } catch (ValidationException ve) {
            System.out.println("  [VALIDATION FAILED]");
            for (String err : ve.getErrors()) {
                System.out.println("    - " + err);
            }
        } catch (LendingException le) {
            System.out.println("  [ERROR] " + le.getMessage());
        }
        return true;
    }

    private List<MenuOption> buildAllowedMainMenuOptions() {
        List<MenuOption> options = new ArrayList<>();

        // Customer Management: OFFICER & ADMIN can create + search; other roles can search/list
        String custLabel = authService.hasRole(Role.OFFICER)
                ? "Customer Management (Create / Search / List)"
                : "Customer Lookup (Search / List)";
        options.add(new MenuOption(custLabel, customerMenu::show));

        // Loan Application Capture: OFFICER & ADMIN can create/edit/submit + view; other roles can view/list
        String loanLabel = authService.hasRole(Role.OFFICER)
                ? "Loan Application Capture (Create / Edit / Submit / View)"
                : "Loan Applications (View Details & History / List)";
        options.add(new MenuOption(loanLabel, loanCaptureMenu::show));

        // Underwriting Review: REVIEWER & ADMIN only
        if (authService.hasRole(Role.REVIEWER)) {
            options.add(new MenuOption(
                    "Review",
                    reviewMenu::show));
        }

        // Credit Approval: CREDIT_APPROVER & ADMIN only
        if (authService.hasRole(Role.CREDIT_APPROVER)) {
            options.add(new MenuOption(
                    "Credit Approval",
                    creditApprovalMenu::show));
        }

        // Simulated Disbursement: DISBURSER & ADMIN only
        if (authService.hasRole(Role.DISBURSER)) {
            options.add(new MenuOption(
                    "Disbursement",
                    disbursementMenu::show));
        }

        // SQL Reports: All authenticated roles
        options.add(new MenuOption("Reports", reportsMenu::show));

        // Background Utilities: All roles can view alerts/runs/core records; ADMIN can also trigger runs
        String utilLabel = authService.hasRole(Role.ADMIN)
                ? "Background Utilities, Alerts & NG_CORE_BANKING"
                : "Alerts, Utility Runs & NG_CORE_BANKING";
        options.add(new MenuOption(utilLabel, utilitiesMenu::show));

        // Admin Menu: ADMIN sees full config/users/rollback; non-admins only see Product Rules (View) & Verification Suite
        if (authService.hasRole(Role.ADMIN)) {
            options.add(new MenuOption(
                    "Admin, Config, Business Date & Verification Suite",
                    adminMenu::show));
        } else {
            options.add(new MenuOption(
                    "Product Rules & Verification",
                    adminMenu::show));
        }

        return options;
    }
}
