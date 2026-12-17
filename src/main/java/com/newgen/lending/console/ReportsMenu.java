package com.newgen.lending.console;

import com.newgen.lending.service.ReportService;

import java.time.LocalDate;

public class ReportsMenu {
    private final ConsoleHelper ui;
    private final ReportService reportService;

    public ReportsMenu(ConsoleHelper ui, ReportService reportService) {
        this.ui = ui;
        this.reportService = reportService;
    }

    public void show() {
        ui.printSubHeader("SQL REPORTS (sql/reports.sql)");
        System.out.println("  1. Application Register");
        System.out.println("  2. Product");
        System.out.println("  3. Disbursement Report");
        System.out.println("  4. Overdue Reviews");
        System.out.println("  5. Customers Without Disbursement");
        System.out.println("  6. Repeat Applicants");
        System.out.println("  0. Back");

        int ch = ui.readInt("Select report: ");
        switch (ch) {
            case 1 -> {
                String product = ui.readOptional("Filter Product [PERSONAL/EDUCATION or blank for ALL]: ", "");
                String status = ui.readOptional("Filter Status [DRAFT/UNDER REVIEW/... or blank for ALL]: ", "");
                ui.printTable(
                        new String[]{"App Number", "Customer", "Product", "Branch", "Amount (INR)", "EMI (INR)", "Status", "Submitted At"},
                        reportService.applicationRegister(product, status));
            }
            case 2 -> {
                ui.printSubHeader("By Product & Status");
                ui.printTable(
                        new String[]{"Product", "Status", "App Count", "Total Requested (INR)"},
                        reportService.productPipelineByProductAndStatus());
                ui.printSubHeader("By Branch & Product");
                ui.printTable(
                        new String[]{"Branch Code", "Branch Name", "Product", "App Count", "Total Requested (INR)"},
                        reportService.productPipelineByBranchAndProduct());
            }
            case 3 -> {
                LocalDate from = ui.readDate("From Date (YYYY-MM-DD): ");
                LocalDate to = ui.readDate("To Date (YYYY-MM-DD): ");
                String gran = ui.readOptional("Granularity [DAILY/MONTHLY/QUARTERLY] (default DAILY): ", "DAILY");
                ui.printSubHeader("" + gran.toUpperCase() + " Disbursement Summary");
                ui.printTable(
                        new String[]{"Period", "Disbursement Count", "Total Disbursed (INR)"},
                        reportService.disbursementByPeriod(gran, from, to));
                ui.printSubHeader("Branch-Wise Disbursement");
                ui.printTable(
                        new String[]{"Branch Code", "Branch Name", "Date", "Count", "Total Disbursed (INR)"},
                        reportService.branchWiseDisbursement(from, to));
            }
            case 4 -> ui.printTable(
                    new String[]{"App Number", "Customer", "Product", "Amount (INR)", "Submitted At", "Days Waiting"},
                    reportService.overdueReviews());
            case 5 -> ui.printTable(
                    new String[]{"Customer ID", "Customer Name", "Mobile", "Total Applications"},
                    reportService.customersWithoutDisbursement());
            case 6 -> ui.printTable(
                    new String[]{"Customer ID", "Customer Name", "Mobile", "App Count", "Total Requested (INR)"},
                    reportService.repeatApplicants());
            default -> {}
        }
    }
}
