package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.util.CurrencyFormatter;
import com.newgen.lending.util.DateTimeUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes the six parameterised SQL reports defined in sql/reports.sql.
 */
public class ReportDao {

    // Report 1: Application Register (filter by product and status)
    public List<String[]> getApplicationRegister(String product, String status) {
        String sql = "SELECT la.application_number, c.name AS customer_name, la.product, "
                + "la.branch_code, la.requested_amount, la.proposed_emi, la.status, la.submitted_at "
                + "FROM loan_application la "
                + "INNER JOIN customer c ON la.customer_id = c.customer_id "
                + "WHERE (? IS NULL OR la.product = ?) "
                + "  AND (? IS NULL OR la.status = ?) "
                + "ORDER BY la.application_id DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product);
            ps.setString(2, product);
            ps.setString(3, status);
            ps.setString(4, status);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp sub = rs.getTimestamp("submitted_at");
                    rows.add(new String[]{
                            rs.getString("application_number"),
                            rs.getString("customer_name"),
                            rs.getString("product"),
                            rs.getString("branch_code"),
                            CurrencyFormatter.format(rs.getBigDecimal("requested_amount")),
                            rs.getBigDecimal("proposed_emi") != null
                                    ? CurrencyFormatter.format(rs.getBigDecimal("proposed_emi")) : "-",
                            rs.getString("status"),
                            sub != null ? DateTimeUtil.formatDateTime(sub.toLocalDateTime()) : "-"
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 1 (Application Register): " + e.getMessage(), e);
        }
    }

    // Report 2A: Product Pipeline (Product & Status)
    public List<String[]> getProductPipelineByProductAndStatus() {
        String sql = "SELECT la.product, la.status, COUNT(*) AS application_count, "
                + "COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount "
                + "FROM loan_application la "
                + "GROUP BY la.product, la.status "
                + "ORDER BY la.product, la.status";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        rs.getString("product"),
                        rs.getString("status"),
                        String.valueOf(rs.getInt("application_count")),
                        CurrencyFormatter.format(rs.getBigDecimal("total_requested_amount"))
                });
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 2A (Product Pipeline): " + e.getMessage(), e);
        }
    }

    // Report 2B: Product Pipeline (Branch & Product)
    public List<String[]> getProductPipelineByBranchAndProduct() {
        String sql = "SELECT la.branch_code, la.branch_name, la.product, COUNT(*) AS application_count, "
                + "COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount "
                + "FROM loan_application la "
                + "GROUP BY la.branch_code, la.branch_name, la.product "
                + "ORDER BY la.branch_code, la.product";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        rs.getString("branch_code"),
                        rs.getString("branch_name"),
                        rs.getString("product"),
                        String.valueOf(rs.getInt("application_count")),
                        CurrencyFormatter.format(rs.getBigDecimal("total_requested_amount"))
                });
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 2B (Branch & Product Pipeline): " + e.getMessage(), e);
        }
    }

    // Report 3A/3B/3C: Daily / Monthly / Quarterly Disbursement
    public List<String[]> getDisbursementByPeriod(String granularity, LocalDate fromDate, LocalDate toDate) {
        String sql = switch (granularity.toUpperCase()) {
            case "MONTHLY" -> "SELECT DATE_FORMAT(d.disbursed_at, '%Y-%m') AS period_label, "
                    + "COUNT(*) AS disbursement_count, COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount "
                    + "FROM disbursement d WHERE DATE(d.disbursed_at) BETWEEN ? AND ? "
                    + "GROUP BY DATE_FORMAT(d.disbursed_at, '%Y-%m') ORDER BY period_label";
            case "QUARTERLY" -> "SELECT CONCAT(YEAR(d.disbursed_at), '-Q', QUARTER(d.disbursed_at)) AS period_label, "
                    + "COUNT(*) AS disbursement_count, COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount "
                    + "FROM disbursement d WHERE DATE(d.disbursed_at) BETWEEN ? AND ? "
                    + "GROUP BY YEAR(d.disbursed_at), QUARTER(d.disbursed_at) "
                    + "ORDER BY YEAR(d.disbursed_at), QUARTER(d.disbursed_at)";
            default -> "SELECT DATE(d.disbursed_at) AS period_label, "
                    + "COUNT(*) AS disbursement_count, COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount "
                    + "FROM disbursement d WHERE DATE(d.disbursed_at) BETWEEN ? AND ? "
                    + "GROUP BY DATE(d.disbursed_at) ORDER BY period_label";
        };
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString("period_label"),
                            String.valueOf(rs.getInt("disbursement_count")),
                            CurrencyFormatter.format(rs.getBigDecimal("total_disbursed_amount"))
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 3 (Disbursement Summary): " + e.getMessage(), e);
        }
    }

    // Report 3D: Branch-wise Disbursement
    public List<String[]> getBranchWiseDisbursement(LocalDate fromDate, LocalDate toDate) {
        String sql = "SELECT la.branch_code, la.branch_name, DATE(d.disbursed_at) AS disbursement_date, "
                + "COUNT(*) AS disbursement_count, COALESCE(SUM(d.amount), 0.00) AS total_disbursed_amount "
                + "FROM disbursement d "
                + "INNER JOIN loan_application la ON d.application_id = la.application_id "
                + "WHERE DATE(d.disbursed_at) BETWEEN ? AND ? "
                + "GROUP BY la.branch_code, la.branch_name, DATE(d.disbursed_at) "
                + "ORDER BY la.branch_code, disbursement_date";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fromDate));
            ps.setDate(2, Date.valueOf(toDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString("branch_code"),
                            rs.getString("branch_name"),
                            rs.getString("disbursement_date"),
                            String.valueOf(rs.getInt("disbursement_count")),
                            CurrencyFormatter.format(rs.getBigDecimal("total_disbursed_amount"))
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 3D (Branch-wise Disbursement): " + e.getMessage(), e);
        }
    }

    // Report 4: Overdue Reviews (UNDER_REVIEW older than threshold days)
    public List<String[]> getOverdueReviews(LocalDate businessDate, int overdueDaysThreshold) {
        String sql = "SELECT la.application_number, c.name AS customer_name, la.product, "
                + "la.requested_amount, la.submitted_at, DATEDIFF(?, DATE(la.submitted_at)) AS days_waiting "
                + "FROM loan_application la "
                + "INNER JOIN customer c ON la.customer_id = c.customer_id "
                + "WHERE la.status = 'UNDER_REVIEW' "
                + "  AND la.submitted_at IS NOT NULL "
                + "  AND DATEDIFF(?, DATE(la.submitted_at)) > ? "
                + "ORDER BY days_waiting DESC, la.submitted_at ASC";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(businessDate));
            ps.setDate(2, Date.valueOf(businessDate));
            ps.setInt(3, overdueDaysThreshold);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp sub = rs.getTimestamp("submitted_at");
                    rows.add(new String[]{
                            rs.getString("application_number"),
                            rs.getString("customer_name"),
                            rs.getString("product"),
                            CurrencyFormatter.format(rs.getBigDecimal("requested_amount")),
                            sub != null ? DateTimeUtil.formatDateTime(sub.toLocalDateTime()) : "-",
                            String.valueOf(rs.getInt("days_waiting"))
                    });
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 4 (Overdue Reviews): " + e.getMessage(), e);
        }
    }

    // Report 5: Customers Without Disbursement
    public List<String[]> getCustomersWithoutDisbursement() {
        String sql = "SELECT c.customer_id, c.name AS customer_name, c.mobile, "
                + "COUNT(la.application_id) AS total_applications "
                + "FROM customer c "
                + "INNER JOIN loan_application la ON c.customer_id = la.customer_id "
                + "WHERE NOT EXISTS ("
                + "    SELECT 1 FROM loan_application la2 "
                + "    INNER JOIN disbursement d ON la2.application_id = d.application_id "
                + "    WHERE la2.customer_id = c.customer_id"
                + ") "
                + "GROUP BY c.customer_id, c.name, c.mobile "
                + "ORDER BY c.customer_id";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        String.valueOf(rs.getLong("customer_id")),
                        rs.getString("customer_name"),
                        rs.getString("mobile"),
                        String.valueOf(rs.getInt("total_applications"))
                });
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 5 (Customers Without Disbursement): " + e.getMessage(), e);
        }
    }

    // Report 6: Repeat Applicants (GROUP BY + HAVING)
    public List<String[]> getRepeatApplicants() {
        String sql = "SELECT c.customer_id, c.name AS customer_name, c.mobile, "
                + "COUNT(la.application_id) AS application_count, "
                + "COALESCE(SUM(la.requested_amount), 0.00) AS total_requested_amount "
                + "FROM customer c "
                + "INNER JOIN loan_application la ON c.customer_id = la.customer_id "
                + "GROUP BY c.customer_id, c.name, c.mobile "
                + "HAVING COUNT(la.application_id) > 1 "
                + "ORDER BY application_count DESC, total_requested_amount DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[]{
                        String.valueOf(rs.getLong("customer_id")),
                        rs.getString("customer_name"),
                        rs.getString("mobile"),
                        String.valueOf(rs.getInt("application_count")),
                        CurrencyFormatter.format(rs.getBigDecimal("total_requested_amount"))
                });
            }
            return rows;
        } catch (SQLException e) {
            throw new LendingException("Error running Report 6 (Repeat Applicants): " + e.getMessage(), e);
        }
    }
}
