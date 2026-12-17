package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.CoreBankingRecord;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class CoreBankingDao {

    public boolean insertIfNotExists(Connection conn, CoreBankingRecord rec) throws SQLException {
        String sql = "INSERT IGNORE INTO NG_CORE_BANKING ("
                + "customer_id, application_id, customer_name, address, dob, kyc_details, "
                + "approved_amount, disbursed_amount, disbursed_date, pushed_at"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, rec.getCustomerId());
            ps.setLong(2, rec.getApplicationId());
            ps.setString(3, rec.getCustomerName());
            ps.setString(4, rec.getAddress());
            ps.setDate(5, Date.valueOf(rec.getDob()));
            ps.setString(6, rec.getKycDetails());
            ps.setBigDecimal(7, rec.getApprovedAmount());
            ps.setBigDecimal(8, rec.getDisbursedAmount());
            ps.setTimestamp(9, Timestamp.valueOf(rec.getDisbursedDate()));
            ps.setTimestamp(10, Timestamp.valueOf(rec.getPushedAt()));
            return ps.executeUpdate() > 0;
        }
    }

    public List<CoreBankingRecord> findAll() {
        String sql = "SELECT core_id, customer_id, application_id, customer_name, address, dob, "
                + "kyc_details, approved_amount, disbursed_amount, disbursed_date, pushed_at "
                + "FROM NG_CORE_BANKING ORDER BY core_id DESC";
        List<CoreBankingRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CoreBankingRecord r = new CoreBankingRecord();
                r.setCoreId(rs.getLong("core_id"));
                r.setCustomerId(rs.getLong("customer_id"));
                r.setApplicationId(rs.getLong("application_id"));
                r.setCustomerName(rs.getString("customer_name"));
                r.setAddress(rs.getString("address"));
                Date dob = rs.getDate("dob");
                if (dob != null) r.setDob(dob.toLocalDate());
                r.setKycDetails(rs.getString("kyc_details"));
                r.setApprovedAmount(rs.getBigDecimal("approved_amount"));
                r.setDisbursedAmount(rs.getBigDecimal("disbursed_amount"));
                Timestamp dd = rs.getTimestamp("disbursed_date");
                if (dd != null) r.setDisbursedDate(dd.toLocalDateTime());
                Timestamp pa = rs.getTimestamp("pushed_at");
                if (pa != null) r.setPushedAt(pa.toLocalDateTime());
                list.add(r);
            }
            return list;
        } catch (SQLException e) {
            throw new LendingException("Error fetching NG_CORE_BANKING records: " + e.getMessage(), e);
        }
    }
}
