package com.newgen.lending.console;

import com.newgen.lending.model.Customer;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.CustomerService;
import com.newgen.lending.util.DateTimeUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerMenu {
    private record MenuOption(String label, Runnable action) {}

    private final ConsoleHelper ui;
    private final AuthService authService;
    private final CustomerService customerService;

    public CustomerMenu(ConsoleHelper ui, AuthService authService, CustomerService customerService) {
        this.ui = ui;
        this.authService = authService;
        this.customerService = customerService;
    }

    public void show() {
        ui.printSubHeader("CUSTOMER MANAGEMENT");
        List<MenuOption> options = new ArrayList<>();

        if (authService.hasRole(Role.OFFICER)) {
            options.add(new MenuOption("Create New Customer", this::createCustomer));
        }
        options.add(new MenuOption("Search Customer by ID", this::searchById));
        options.add(new MenuOption("Search Customer by Mobile", this::searchByMobile));
        options.add(new MenuOption("Search Customer by Name", this::searchByName));
        options.add(new MenuOption("List All Customers", () -> printCustomers(customerService.listAll())));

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

    private void createCustomer() {
        ui.requireRole(authService, Role.OFFICER);
        String name = ui.readNonEmpty("Full Name: ");
        LocalDate dob = ui.readDate("Date of Birth (YYYY-MM-DD): ");
        String mobile = ui.readNonEmpty("Mobile (10 digits): ");
        String address = ui.readNonEmpty("Address: ");
        String kycType = ui.readOptional("KYC Type [PAN/AADHAAR] (default PAN): ", "PAN");
        String kycNumber = ui.readNonEmpty("KYC Number: ");
        Customer c = customerService.createCustomer(name, dob, mobile, address, kycType, kycNumber);
        System.out.println("  [OK] Customer created with ID: " + c.getCustomerId());
    }

    private void searchById() {
        long id = ui.readLong("Enter Customer ID: ");
        Optional<Customer> c = customerService.findById(id);
        c.ifPresentOrElse(
                cust -> printCustomers(List.of(cust)),
                () -> System.out.println("  [!] Customer not found."));
    }

    private void searchByMobile() {
        String mob = ui.readNonEmpty("Enter 10-digit Mobile: ");
        Optional<Customer> c = customerService.findByMobile(mob);
        c.ifPresentOrElse(
                cust -> printCustomers(List.of(cust)),
                () -> System.out.println("  [!] Customer not found."));
    }

    private void searchByName() {
        String name = ui.readNonEmpty("Enter Name (partial allowed): ");
        printCustomers(customerService.searchByName(name));
    }

    private void printCustomers(List<Customer> customers) {
        String[] headers = {"ID", "Name", "DOB", "Mobile", "KYC Details", "Address"};
        List<String[]> rows = new ArrayList<>();
        for (Customer c : customers) {
            rows.add(new String[]{
                    String.valueOf(c.getCustomerId()),
                    c.getName(),
                    DateTimeUtil.formatDate(c.getDateOfBirth()),
                    c.getMobile(),
                    c.getKycDetails(),
                    c.getAddress()
            });
        }
        ui.printTable(headers, rows);
    }
}
