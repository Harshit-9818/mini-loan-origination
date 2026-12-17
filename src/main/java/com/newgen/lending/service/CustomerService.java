package com.newgen.lending.service;

import com.newgen.lending.dao.CustomerDao;
import com.newgen.lending.exception.ValidationException;
import com.newgen.lending.model.Customer;
import com.newgen.lending.util.DateTimeUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerService {
    private final CustomerDao customerDao;

    public CustomerService(CustomerDao customerDao) {
        this.customerDao = customerDao;
    }

    public Customer createCustomer(String name, LocalDate dob, String mobile,
                                   String address, String kycType, String kycNumber) {
        List<String> errors = new ArrayList<>();
        if (name == null || name.isBlank()) {
            errors.add("Customer name is required.");
        }
        if (dob == null) {
            errors.add("Date of birth is required.");
        } else if (dob.isAfter(DateTimeUtil.currentBusinessDate())) {
            errors.add("Date of birth cannot be in the future.");
        }
        if (mobile == null || !mobile.matches("^[0-9]{10}$")) {
            errors.add("Mobile number must contain exactly 10 digits.");
        } else if (customerDao.findByMobile(mobile).isPresent()) {
            errors.add("A customer with mobile number " + mobile + " already exists.");
        }
        if (address == null || address.isBlank()) {
            errors.add("Customer address is required.");
        }
        if (kycNumber == null || kycNumber.isBlank()) {
            errors.add("KYC number is required.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        Customer c = new Customer();
        c.setName(name.trim());
        c.setDateOfBirth(dob);
        c.setMobile(mobile.trim());
        c.setAddress(address.trim());
        c.setKycType((kycType == null || kycType.isBlank()) ? "PAN" : kycType.trim().toUpperCase());
        c.setKycNumber(kycNumber.trim().toUpperCase());
        c.setCreatedAt(DateTimeUtil.currentBusinessTimestamp());
        return customerDao.insert(c);
    }

    public Optional<Customer> findById(long id) {
        return customerDao.findById(id);
    }

    public Optional<Customer> findByMobile(String mobile) {
        return customerDao.findByMobile(mobile);
    }

    public List<Customer> searchByName(String nameFragment) {
        return customerDao.searchByName(nameFragment);
    }

    public List<Customer> listAll() {
        return customerDao.findAll();
    }
}
