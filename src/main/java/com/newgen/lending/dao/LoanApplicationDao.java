package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.ProductType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoanApplicationDao {

    private static final String BASE_SELECT =
            "SELECT la.*, c.name AS customer_name "
            + "FROM loan_application la "
            + "INNER JOIN customer c ON la.customer_id = c.customer_id ";

    public LoanApplication insert(Connection conn, LoanApplication app) throws SQLException {
        String sql = "INSERT INTO loan_application ("
                + "application_number, customer_id, product, branch_code, branch_name, "
                + "requested_amount, tenure_months, monthly_income, existing_monthly_obligations, "
                + "has_co_borrower, status, created_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, app.getApplicationNumber());
            ps.setLong(2, app.getCustomerId());
            ps.setString(3, app.getProduct().name());
            ps.setString(4, app.getBranchCode());
            ps.setString(5, app.getBranchName());
            ps.setBigDecimal(6, app.getRequestedAmount());
            ps.setInt(7, app.getTenureMonths());
            ps.setBigDecimal(8, app.getMonthlyIncome());
            ps.setBigDecimal(9, app.getExistingMonthlyObligations());
            ps.setBoolean(10, app.isHasCoBorrower());
            ps.setString(11, app.getStatus().name());
            ps.setTimestamp(12, Timestamp.valueOf(app.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    app.setApplicationId(keys.getLong(1));
                }
            }
            return app;
        }
    }

    public void updateDraft(Connection conn, LoanApplication app) throws SQLException {
        String sql = "UPDATE loan_application SET "
                + "branch_code = ?, branch_name = ?, requested_amount = ?, tenure_months = ?, "
                + "monthly_income = ?, existing_monthly_obligations = ?, has_co_borrower = ? "
                + "WHERE application_id = ? AND status = 'DRAFT'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getBranchCode());
            ps.setString(2, app.getBranchName());
            ps.setBigDecimal(3, app.getRequestedAmount());
            ps.setInt(4, app.getTenureMonths());
            ps.setBigDecimal(5, app.getMonthlyIncome());
            ps.setBigDecimal(6, app.getExistingMonthlyObligations());
            ps.setBoolean(7, app.isHasCoBorrower());
            ps.setLong(8, app.getApplicationId());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Draft update failed: application is no longer in DRAFT status.");
            }
        }
    }

    public void updateSubmissionAssessment(Connection conn, LoanApplication app) throws SQLException {
        String sql = "UPDATE loan_application SET "
                + "annual_interest_rate = ?, proposed_emi = ?, foir_percentage = ?, "
                + "eligible = ?, eligibility_reasons = ?, status = ?, submitted_at = ?, decision_reason = ? "
                + "WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, app.getAnnualInterestRate());
            ps.setBigDecimal(2, app.getProposedEmi());
            ps.setBigDecimal(3, app.getFoirPercentage());
            if (app.getEligible() == null) {
                ps.setNull(4, Types.BOOLEAN);
            } else {
                ps.setBoolean(4, app.getEligible());
            }
            ps.setString(5, app.getEligibilityReasons());
            ps.setString(6, app.getStatus().name());
            ps.setTimestamp(7, Timestamp.valueOf(app.getSubmittedAt()));
            ps.setString(8, app.getDecisionReason());
            ps.setLong(9, app.getApplicationId());
            ps.executeUpdate();
        }
    }

    public void updateReviewerDecision(Connection conn, LoanApplication app) throws SQLException {
        String sql = "UPDATE loan_application SET "
                + "status = ?, decided_at = ?, reviewer_code = ?, decision_reason = ? "
                + "WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getStatus().name());
            ps.setTimestamp(2, Timestamp.valueOf(app.getDecidedAt()));
            ps.setString(3, app.getReviewerCode());
            ps.setString(4, app.getDecisionReason());
            ps.setLong(5, app.getApplicationId());
            ps.executeUpdate();
        }
    }

    public void updateCreditApproval(Connection conn, LoanApplication app) throws SQLException {
        String sql = "UPDATE loan_application SET "
                + "status = ?, approved_at = ?, approver_code = ?, decision_reason = ?, application_form_path = ? "
                + "WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getStatus().name());
            if (app.getApprovedAt() != null) {
                ps.setTimestamp(2, Timestamp.valueOf(app.getApprovedAt()));
            } else {
                ps.setNull(2, Types.TIMESTAMP);
            }
            ps.setString(3, app.getApproverCode());
            ps.setString(4, app.getDecisionReason());
            ps.setString(5, app.getApplicationFormPath());
            ps.setLong(6, app.getApplicationId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(Connection conn, long applicationId, ApplicationStatus newStatus) throws SQLException {
        String sql = "UPDATE loan_application SET status = ? WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            ps.setLong(2, applicationId);
            ps.executeUpdate();
        }
    }

    public boolean existsActiveApplication(Connection conn, long customerId, ProductType product, Long excludeAppId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM loan_application "
                + "WHERE customer_id = ? AND product = ? "
                + "AND status IN ('DRAFT', 'UNDER_REVIEW', 'CREDIT_APPROVAL', 'APPROVED') "
                + (excludeAppId != null ? "AND application_id <> ?" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            ps.setString(2, product.name());
            if (excludeAppId != null) {
                ps.setLong(3, excludeAppId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public Optional<LoanApplication> findById(long applicationId) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return findById(conn, applicationId);
        } catch (SQLException e) {
            throw new LendingException("Error fetching application by ID: " + e.getMessage(), e);
        }
    }

    public Optional<LoanApplication> findById(Connection conn, long applicationId) throws SQLException {
        String sql = BASE_SELECT + "WHERE la.application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<LoanApplication> findByNumber(String applicationNumber) {
        String sql = BASE_SELECT + "WHERE la.application_number = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, applicationNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new LendingException("Error fetching application by number: " + e.getMessage(), e);
        }
    }

    public List<LoanApplication> findByStatus(ApplicationStatus status) {
        String sql = BASE_SELECT + "WHERE la.status = ? ORDER BY la.application_id DESC";
        List<LoanApplication> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error fetching applications by status: " + e.getMessage(), e);
        }
    }

    public List<LoanApplication> findAll() {
        String sql = BASE_SELECT + "ORDER BY la.application_id DESC";
        List<LoanApplication> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error listing applications: " + e.getMessage(), e);
        }
    }

    public List<LoanApplication> findReadyForCorePush(Connection conn) throws SQLException {
        String sql = BASE_SELECT
                + "WHERE la.status IN ('CORE_BANKING_PUSH', 'DISBURSED') "
                + "AND NOT EXISTS (SELECT 1 FROM NG_CORE_BANKING cb WHERE cb.application_id = la.application_id) "
                + "ORDER BY la.application_id ASC";
        List<LoanApplication> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private LoanApplication mapRow(ResultSet rs) throws SQLException {
        LoanApplication a = new LoanApplication();
        a.setApplicationId(rs.getLong("application_id"));
        a.setApplicationNumber(rs.getString("application_number"));
        a.setCustomerId(rs.getLong("customer_id"));
        a.setCustomerName(rs.getString("customer_name"));
        a.setProduct(ProductType.valueOf(rs.getString("product")));
        a.setBranchCode(rs.getString("branch_code"));
        a.setBranchName(rs.getString("branch_name"));
        a.setRequestedAmount(rs.getBigDecimal("requested_amount"));
        a.setTenureMonths(rs.getInt("tenure_months"));
        a.setMonthlyIncome(rs.getBigDecimal("monthly_income"));
        a.setExistingMonthlyObligations(rs.getBigDecimal("existing_monthly_obligations"));
        a.setHasCoBorrower(rs.getBoolean("has_co_borrower"));
        a.setAnnualInterestRate(rs.getBigDecimal("annual_interest_rate"));
        a.setProposedEmi(rs.getBigDecimal("proposed_emi"));
        a.setFoirPercentage(rs.getBigDecimal("foir_percentage"));
        Object eligObj = rs.getObject("eligible");
        a.setEligible(eligObj == null ? null : rs.getBoolean("eligible"));
        a.setEligibilityReasons(rs.getString("eligibility_reasons"));
        a.setStatus(ApplicationStatus.valueOf(rs.getString("status")));
        a.setCreatedAt(toLocalDateTime(rs.getTimestamp("created_at")));
        a.setSubmittedAt(toLocalDateTime(rs.getTimestamp("submitted_at")));
        a.setDecidedAt(toLocalDateTime(rs.getTimestamp("decided_at")));
        a.setReviewerCode(rs.getString("reviewer_code"));
        a.setDecisionReason(rs.getString("decision_reason"));
        a.setApprovedAt(toLocalDateTime(rs.getTimestamp("approved_at")));
        a.setApproverCode(rs.getString("approver_code"));
        a.setApplicationFormPath(rs.getString("application_form_path"));
        return a;
    }

    private java.time.LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }
}
