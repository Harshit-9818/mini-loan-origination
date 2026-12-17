package com.newgen.lending.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Customer {
    private long customerId;
    private String name;
    private LocalDate dateOfBirth;
    private String mobile;
    private String address;
    private String kycType;
    private String kycNumber;
    private LocalDateTime createdAt;

    public Customer() {}

    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getKycType() { return kycType; }
    public void setKycType(String kycType) { this.kycType = kycType; }

    public String getKycNumber() { return kycNumber; }
    public void setKycNumber(String kycNumber) { this.kycNumber = kycNumber; }

    public String getKycDetails() {
        return (kycType != null ? kycType : "KYC") + ": " + (kycNumber != null ? kycNumber : "N/A");
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
