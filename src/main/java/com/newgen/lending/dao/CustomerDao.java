package com.newgen.lending.dao;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.Customer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao {

    public Customer insert(Customer customer) {
        String sql = "INSERT INTO customer (name, date_of_birth, mobile, address, kyc_type, kyc_number, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getName());
            ps.setDate(2, Date.valueOf(customer.getDateOfBirth()));
            ps.setString(3, customer.getMobile());
            ps.setString(4, customer.getAddress());
            ps.setString(5, customer.getKycType());
            ps.setString(6, customer.getKycNumber());
            ps.setTimestamp(7, Timestamp.valueOf(customer.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    customer.setCustomerId(keys.getLong(1));
                }
            }
            return customer;
        } catch (SQLException e) {
            throw new LendingException("Database error while creating customer: " + e.getMessage(), e);
        }
    }

    public Optional<Customer> findById(long customerId) {
        try (Connection conn = DatabaseManager.getConnection()) {
            return findById(conn, customerId);
        } catch (SQLException e) {
            throw new LendingException("Error fetching customer by ID: " + e.getMessage(), e);
        }
    }

    public Optional<Customer> findById(Connection conn, long customerId) throws SQLException {
        String sql = "SELECT customer_id, name, date_of_birth, mobile, address, kyc_type, kyc_number, created_at "
                + "FROM customer WHERE customer_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<Customer> findByMobile(String mobile) {
        String sql = "SELECT customer_id, name, date_of_birth, mobile, address, kyc_type, kyc_number, created_at "
                + "FROM customer WHERE mobile = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, mobile);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new LendingException("Error fetching customer by mobile: " + e.getMessage(), e);
        }
    }

    public List<Customer> searchByName(String nameFragment) {
        String sql = "SELECT customer_id, name, date_of_birth, mobile, address, kyc_type, kyc_number, created_at "
                + "FROM customer WHERE LOWER(name) LIKE LOWER(?) ORDER BY customer_id";
        List<Customer> results = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + nameFragment.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new LendingException("Error searching customers by name: " + e.getMessage(), e);
        }
    }

    public List<Customer> findAll() {
        String sql = "SELECT customer_id, name, date_of_birth, mobile, address, kyc_type, kyc_number, created_at "
                + "FROM customer ORDER BY customer_id";
        List<Customer> results = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new LendingException("Error listing customers: " + e.getMessage(), e);
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getLong("customer_id"));
        c.setName(rs.getString("name"));
        Date dob = rs.getDate("date_of_birth");
        if (dob != null) c.setDateOfBirth(dob.toLocalDate());
        c.setMobile(rs.getString("mobile"));
        c.setAddress(rs.getString("address"));
        c.setKycType(rs.getString("kyc_type"));
        c.setKycNumber(rs.getString("kyc_number"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) c.setCreatedAt(ts.toLocalDateTime());
        return c;
    }
}
