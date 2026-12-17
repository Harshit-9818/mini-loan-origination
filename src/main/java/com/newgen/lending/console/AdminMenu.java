package com.newgen.lending.console;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.model.ProductRule;
import com.newgen.lending.model.ProductType;
import com.newgen.lending.model.Role;
import com.newgen.lending.model.User;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.LoanApplicationService;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;
import com.newgen.lending.util.VerificationRunner;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AdminMenu {
    private record MenuOption(String label, Runnable action) {}

    private final ConsoleHelper ui;
    private final AuthService authService;
    private final LoanApplicationService loanService;

    public AdminMenu(ConsoleHelper ui, AuthService authService, LoanApplicationService loanService) {
        this.ui = ui;
        this.authService = authService;
        this.loanService = loanService;
    }

    public void show() {
        boolean isAdmin = authService.hasRole(Role.ADMIN);
        ui.printSubHeader(isAdmin ? "ADMIN, CONFIGURATION & VERIFICATION" : "PRODUCT RULES & VERIFICATION");

        List<MenuOption> options = new ArrayList<>();
        if (isAdmin) {
            options.add(new MenuOption(
                    "Change Business Date (Current: " + DateTimeUtil.formatDate(DateTimeUtil.currentBusinessDate()) + ")",
                    this::changeBusinessDate));
            options.add(new MenuOption("View / Update Product Rules", this::manageProductRules));
            options.add(new MenuOption("Register New User", this::registerUser));
            options.add(new MenuOption("List All Users", this::listUsers));
            options.add(new MenuOption("Demonstrate Controlled Transaction Failure & Rollback", this::rollbackDemo));
        } else {
            options.add(new MenuOption("View Product Rules", this::manageProductRules));
        }
        options.add(new MenuOption("Run Built-in Verification Suite", this::runVerificationSuite));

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

    private void changeBusinessDate() {
        ui.requireRole(authService, Role.ADMIN);
        LocalDate newDate = ui.readDate("Enter new Business Date (YYYY-MM-DD): ");
        AppConfig.getInstance().setBusinessDate(newDate);
        System.out.println("  [OK] Business date updated to " + DateTimeUtil.formatDate(newDate));
    }

    private void registerUser() {
        ui.requireRole(authService, Role.ADMIN);
        String uname = ui.readNonEmpty("Username: ");
        String pwd = ui.readNonEmpty("Password (min 6 chars): ");
        String full = ui.readNonEmpty("Full Name: ");
        System.out.println("  Roles: OFFICER, REVIEWER, CREDIT_APPROVER, DISBURSER, ADMIN");
        Role role = Role.valueOf(ui.readNonEmpty("Role: ").toUpperCase());
        String code = ui.readNonEmpty("User Code (e.g. OFF002): ");
        User u = authService.registerUser(uname, pwd, full, role, code);
        System.out.println("  [OK] User registered: " + u.getUsername() + " (" + u.getRole() + ")");
    }

    private void listUsers() {
        ui.requireRole(authService, Role.ADMIN);
        List<String[]> rows = new ArrayList<>();
        for (User u : authService.listAllUsers()) {
            rows.add(new String[]{
                    String.valueOf(u.getUserId()),
                    u.getUsername(),
                    u.getUserCode(),
                    u.getFullName(),
                    u.getRole().name(),
                    u.isActive() ? "Active" : "Inactive"
            });
        }
        ui.printTable(new String[]{"ID", "Username", "Code", "Full Name", "Role", "Status"}, rows);
    }

    private void rollbackDemo() {
        ui.requireRole(authService, Role.ADMIN);
        long appId = ui.readLong("Enter an existing Application ID for rollback test: ");
        String msg = loanService.demonstrateControlledRollback(
                appId, authService.getCurrentUser().getUserCode());
        System.out.println("  [ROLLBACK DEMO] " + msg);
    }

    private void runVerificationSuite() {
        ui.printSubHeader("VERIFICATION SELF-TEST RESULTS");
        for (String line : VerificationRunner.runAllChecks()) {
            System.out.println("  " + line);
        }
    }

    private void manageProductRules() {
        AppConfig cfg = AppConfig.getInstance();
        List<String[]> rows = new ArrayList<>();
        for (ProductRule r : cfg.getAllProductRules().values()) {
            rows.add(new String[]{
                    r.getProductType().name(),
                    CurrencyFormatter.format(r.getMinAmount()),
                    CurrencyFormatter.format(r.getMaxAmount()),
                    r.getMinTenureMonths() + "-" + r.getMaxTenureMonths() + "m",
                    CurrencyFormatter.format(r.getMinMonthlyIncome()),
                    r.getAnnualInterestRate() + "%",
                    r.isCoBorrowerAllowed() ? "Yes" : "No"
            });
        }
        ui.printTable(new String[]{"Product", "Min Amt", "Max Amt", "Tenure", "Min Income", "Rate", "Co-Borrower"}, rows);

        if (authService.hasRole(Role.ADMIN) && ui.readYesNo("Update a product's rules in memory?")) {
            ProductType pt = ui.readProductType();
            ProductRule rule = cfg.getProductRule(pt);
            rule.setMinAmount(ui.readBigDecimal("New Min Amount (" + rule.getMinAmount() + "): "));
            rule.setMaxAmount(ui.readBigDecimal("New Max Amount (" + rule.getMaxAmount() + "): "));
            rule.setMinTenureMonths(ui.readInt("New Min Tenure (" + rule.getMinTenureMonths() + "): "));
            rule.setMaxTenureMonths(ui.readInt("New Max Tenure (" + rule.getMaxTenureMonths() + "): "));
            rule.setMinMonthlyIncome(ui.readBigDecimal("New Min Monthly Income (" + rule.getMinMonthlyIncome() + "): "));
            rule.setAnnualInterestRate(ui.readBigDecimal("New Annual Interest Rate % (" + rule.getAnnualInterestRate() + "): "));
            System.out.println("  [OK] Updated " + pt + " product rules.");
        }
    }
}
