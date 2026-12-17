package com.newgen.lending.console;

import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductType;
import com.newgen.lending.model.Role;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.util.CurrencyFormatter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleHelper {
    private final Scanner scanner;

    public ConsoleHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public void printBanner(String title) {
        String bar = "==========================================================================";
        System.out.println();
        System.out.println(bar);
        System.out.println("  " + title);
        System.out.println(bar);
    }

    public void printSubHeader(String title) {
        System.out.println();
        System.out.println("--- " + title + " ---");
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readNonEmpty(String prompt) {
        while (true) {
            String val = readLine(prompt);
            if (!val.isEmpty()) {
                return val;
            }
            System.out.println("  [!] Value cannot be empty. Please try again.");
        }
    }

    public String readOptional(String prompt, String defaultVal) {
        String val = readLine(prompt);
        return val.isEmpty() ? defaultVal : val;
    }

    public int readInt(String prompt) {
        while (true) {
            String val = readLine(prompt);
            try {
                return Integer.parseInt(val);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid whole number.");
            }
        }
    }

    public long readLong(String prompt) {
        while (true) {
            String val = readLine(prompt);
            try {
                return Long.parseLong(val);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid numeric ID.");
            }
        }
    }

    public BigDecimal readBigDecimal(String prompt) {
        while (true) {
            String val = readLine(prompt).replace(",", "");
            try {
                return new BigDecimal(val);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Please enter a valid numeric amount (e.g. 100000 or 5000.50).");
            }
        }
    }

    public LocalDate readDate(String prompt) {
        while (true) {
            String val = readLine(prompt);
            try {
                return LocalDate.parse(val);
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Invalid date format. Use YYYY-MM-DD (e.g. 1998-05-15).");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String val = readLine(prompt + " (Y/N): ").toUpperCase();
            if ("Y".equals(val) || "YES".equals(val)) return true;
            if ("N".equals(val) || "NO".equals(val)) return false;
            System.out.println("  [!] Please enter Y or N.");
        }
    }

    public ProductType readProductType() {
        while (true) {
            String val = readNonEmpty("Product [1=PERSONAL, 2=EDUCATION]: ").toUpperCase();
            if ("1".equals(val) || "PERSONAL".equals(val)) return ProductType.PERSONAL;
            if ("2".equals(val) || "EDUCATION".equals(val)) return ProductType.EDUCATION;
            System.out.println("  [!] Please choose 1 (PERSONAL) or 2 (EDUCATION).");
        }
    }

    public void requireRole(AuthService authService, Role required) {
        if (!authService.hasRole(required)) {
            throw new LendingException("Access denied. This action requires role: " + required + " or ADMIN.");
        }
    }

    public void printApplications(List<LoanApplication> apps) {
        String[] headers = {"ID", "App Number", "Customer", "Product", "Amount (INR)", "Tenure", "EMI (INR)", "FOIR%", "Status"};
        List<String[]> rows = new ArrayList<>();
        for (LoanApplication a : apps) {
            rows.add(new String[]{
                    String.valueOf(a.getApplicationId()),
                    a.getApplicationNumber(),
                    a.getCustomerName() != null ? a.getCustomerName() : String.valueOf(a.getCustomerId()),
                    a.getProduct().name(),
                    CurrencyFormatter.format(a.getRequestedAmount()),
                    a.getTenureMonths() + "m",
                    a.getProposedEmi() != null ? CurrencyFormatter.format(a.getProposedEmi()) : "-",
                    a.getFoirPercentage() != null ? a.getFoirPercentage().toString() : "-",
                    a.getStatus().name()
            });
        }
        printTable(headers, rows);
    }

    public void printTable(String[] headers, List<String[]> rows) {
        if (rows == null || rows.isEmpty()) {
            System.out.println("  (No records found.)");
            return;
        }
        int cols = headers.length;
        int[] widths = new int[cols];
        for (int i = 0; i < cols; i++) {
            widths[i] = headers[i].length();
        }
        for (String[] row : rows) {
            for (int i = 0; i < cols && i < row.length; i++) {
                String cell = row[i] == null ? "" : row[i];
                if (cell.length() > widths[i]) {
                    widths[i] = Math.min(cell.length(), 42);
                }
            }
        }

        String separator = buildSeparator(widths);
        System.out.println(separator);
        System.out.println(buildRow(headers, widths));
        System.out.println(separator);
        for (String[] row : rows) {
            System.out.println(buildRow(row, widths));
        }
        System.out.println(separator);
        System.out.println("  Total rows: " + rows.size());
    }

    private String buildSeparator(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int w : widths) {
            sb.append("-".repeat(w + 2)).append("+");
        }
        return sb.toString();
    }

    private String buildRow(String[] values, int[] widths) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < widths.length; i++) {
            String v = (i < values.length && values[i] != null) ? values[i] : "";
            if (v.length() > widths[i]) {
                v = v.substring(0, widths[i] - 3) + "...";
            }
            sb.append(" ").append(String.format("%-" + widths[i] + "s", v)).append(" |");
        }
        return sb.toString();
    }
}
