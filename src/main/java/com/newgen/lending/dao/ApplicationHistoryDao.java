package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.ApplicationHistory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ApplicationHistoryDao {

    public void insert(Connection conn, ApplicationHistory h) throws SQLException {
        String sql = "INSERT INTO application_history "
                + "(application_id, action, old_status, new_status, performed_by, performed_at, remarks) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, h.getApplicationId());
            ps.setString(2, h.getAction());
            ps.setString(3, h.getOldStatus());
            ps.setString(4, h.getNewStatus());
            ps.setString(5, h.getPerformedBy());
            ps.setTimestamp(6, Timestamp.valueOf(h.getPerformedAt()));
            ps.setString(7, h.getRemarks());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    h.setHistoryId(keys.getLong(1));
                }
            }
        }
    }

    public List<ApplicationHistory> findByApplicationId(long applicationId) {
        String sql = "SELECT history_id, application_id, action, old_status, new_status, performed_by, performed_at, remarks "
                + "FROM application_history WHERE application_id = ? ORDER BY history_id ASC";
        List<ApplicationHistory> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApplicationHistory h = new ApplicationHistory();
                    h.setHistoryId(rs.getLong("history_id"));
                    h.setApplicationId(rs.getLong("application_id"));
                    h.setAction(rs.getString("action"));
                    h.setOldStatus(rs.getString("old_status"));
                    h.setNewStatus(rs.getString("new_status"));
                    h.setPerformedBy(rs.getString("performed_by"));
                    Timestamp ts = rs.getTimestamp("performed_at");
                    if (ts != null) h.setPerformedAt(ts.toLocalDateTime());
                    h.setRemarks(rs.getString("remarks"));
                    list.add(h);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error fetching application history: " + e.getMessage(), e);
        }
    }
}
