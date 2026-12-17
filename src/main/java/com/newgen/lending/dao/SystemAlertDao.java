package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.SystemAlert;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SystemAlertDao {

    /**
     * Inserts a REVIEW_OVERDUE alert idempotently using INSERT IGNORE against UNIQUE(application_id, alert_type).
     * Returns true if a new alert row was inserted, false if it already existed.
     */
    public boolean insertIfNotExists(Connection conn, long applicationId, String alertType,
                                     LocalDateTime createdAt, String message) throws SQLException {
        String sql = "INSERT IGNORE INTO system_alerts (application_id, alert_type, created_at, alert_message) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            ps.setString(2, alertType);
            ps.setTimestamp(3, Timestamp.valueOf(createdAt));
            ps.setString(4, message);
            return ps.executeUpdate() > 0;
        }
    }

    public List<SystemAlert> findAll() {
        String sql = "SELECT alert_id, application_id, alert_type, created_at, alert_message "
                + "FROM system_alerts ORDER BY alert_id DESC";
        List<SystemAlert> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SystemAlert a = new SystemAlert();
                a.setAlertId(rs.getLong("alert_id"));
                a.setApplicationId(rs.getLong("application_id"));
                a.setAlertType(rs.getString("alert_type"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) a.setCreatedAt(ts.toLocalDateTime());
                a.setAlertMessage(rs.getString("alert_message"));
                list.add(a);
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error listing system alerts: " + e.getMessage(), e);
        }
    }
}
