package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.UtilityRun;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class UtilityRunDao {

    public void insert(UtilityRun run) {
        String sql = "INSERT INTO utility_run "
                + "(utility_name, started_at, completed_at, result, applications_processed, alerts_created, error_message) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, run.getUtilityName());
            ps.setTimestamp(2, Timestamp.valueOf(run.getStartedAt()));
            ps.setTimestamp(3, run.getCompletedAt() != null ? Timestamp.valueOf(run.getCompletedAt()) : null);
            ps.setString(4, run.getResult());
            ps.setInt(5, run.getApplicationsProcessed());
            ps.setInt(6, run.getAlertsCreated());
            ps.setString(7, run.getErrorMessage());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    run.setRunId(keys.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new LendingException("Error saving utility run log: " + e.getMessage(), e);
        }
    }

    public List<UtilityRun> findRecent(int limit) {
        String sql = "SELECT run_id, utility_name, started_at, completed_at, result, "
                + "applications_processed, alerts_created, error_message "
                + "FROM utility_run ORDER BY run_id DESC LIMIT ?";
        List<UtilityRun> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    UtilityRun r = new UtilityRun();
                    r.setRunId(rs.getLong("run_id"));
                    r.setUtilityName(rs.getString("utility_name"));
                    Timestamp st = rs.getTimestamp("started_at");
                    if (st != null) r.setStartedAt(st.toLocalDateTime());
                    Timestamp ct = rs.getTimestamp("completed_at");
                    if (ct != null) r.setCompletedAt(ct.toLocalDateTime());
                    r.setResult(rs.getString("result"));
                    r.setApplicationsProcessed(rs.getInt("applications_processed"));
                    r.setAlertsCreated(rs.getInt("alerts_created"));
                    r.setErrorMessage(rs.getString("error_message"));
                    list.add(r);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error fetching utility runs: " + e.getMessage(), e);
        }
    }
}
