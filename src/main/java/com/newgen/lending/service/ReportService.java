package com.newgen.lending.service;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.dao.ReportDao;
import com.newgen.lending.util.DateTimeUtil;

import java.time.LocalDate;
import java.util.List;

public class ReportService {
    private final ReportDao reportDao;

    public ReportService(ReportDao reportDao) {
        this.reportDao = reportDao;
    }

    public List<String[]> applicationRegister(String product, String status) {
        return reportDao.getApplicationRegister(
                (product == null || product.isBlank()) ? null : product.trim().toUpperCase(),
                (status == null || status.isBlank()) ? null : status.trim().toUpperCase());
    }

    public List<String[]> productPipelineByProductAndStatus() {
        return reportDao.getProductPipelineByProductAndStatus();
    }

    public List<String[]> productPipelineByBranchAndProduct() {
        return reportDao.getProductPipelineByBranchAndProduct();
    }

    public List<String[]> disbursementByPeriod(String granularity, LocalDate fromDate, LocalDate toDate) {
        return reportDao.getDisbursementByPeriod(granularity, fromDate, toDate);
    }

    public List<String[]> branchWiseDisbursement(LocalDate fromDate, LocalDate toDate) {
        return reportDao.getBranchWiseDisbursement(fromDate, toDate);
    }

    public List<String[]> overdueReviews() {
        return reportDao.getOverdueReviews(
                DateTimeUtil.currentBusinessDate(),
                AppConfig.getInstance().getOverdueDaysThreshold());
    }

    public List<String[]> customersWithoutDisbursement() {
        return reportDao.getCustomersWithoutDisbursement();
    }

    public List<String[]> repeatApplicants() {
        return reportDao.getRepeatApplicants();
    }
}
