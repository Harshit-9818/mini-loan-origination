package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.Disbursement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

public class DisbursementDao {

    public Disbursement insert(Connection conn, Disbursement d) throws SQLException {
        String sql = "INSERT INTO disbursement (application_id, reference_number, amount, disbursed_at, disbursed_by) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, d.getApplicationId());
            ps.setString(2, d.getReferenceNumber());
            ps.setBigDecimal(3, d.getAmount());
            ps.setTimestamp(4, Timestamp.valueOf(d.getDisbursedAt()));
            ps.setString(5, d.getDisbursedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    d.setDisbursementId(keys.getLong(1));
                }
            }
            return d;
        }
    }

    public boolean existsByApplicationId(Connection conn, long applicationId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM disbursement WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public boolean existsByReference(Connection conn, String reference) throws SQLException {
        String sql = "SELECT COUNT(*) FROM disbursement WHERE reference_number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, reference);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public Optional<Disbursement> findByApplicationId(long applicationId) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return findByApplicationId(conn, applicationId);
        } catch (SQLException e) {
            throw new LendingException("Error fetching disbursement: " + e.getMessage(), e);
        }
    }

    public Optional<Disbursement> findByApplicationId(Connection conn, long applicationId) throws SQLException {
        String sql = "SELECT disbursement_id, application_id, reference_number, amount, disbursed_at, disbursed_by "
                + "FROM disbursement WHERE application_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Disbursement d = new Disbursement();
                    d.setDisbursementId(rs.getLong("disbursement_id"));
                    d.setApplicationId(rs.getLong("application_id"));
                    d.setReferenceNumber(rs.getString("reference_number"));
                    d.setAmount(rs.getBigDecimal("amount"));
                    Timestamp ts = rs.getTimestamp("disbursed_at");
                    if (ts != null) d.setDisbursedAt(ts.toLocalDateTime());
                    d.setDisbursedBy(rs.getString("disbursed_by"));
                    return Optional.of(d);
                }
                return Optional.empty();
            }
        }
    }
}
