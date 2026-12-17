package com.newgen.lending.service;

import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.dao.ApplicationHistoryDao;
import com.newgen.lending.dao.CoreBankingDao;
import com.newgen.lending.dao.CustomerDao;
import com.newgen.lending.dao.DisbursementDao;
import com.newgen.lending.dao.LoanApplicationDao;
import com.newgen.lending.dao.UtilityRunDao;
import com.newgen.lending.model.ApplicationHistory;
import com.newgen.lending.model.ApplicationStatus;
import com.newgen.lending.model.CoreBankingRecord;
import com.newgen.lending.model.Customer;
import com.newgen.lending.model.Disbursement;
import com.newgen.lending.model.LoanApplication;
import com.newgen.lending.model.UtilityRun;
import com.newgen.lending.util.DateTimeUtil;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Continuously running utility that pushes disbursed applications into NG_CORE_BANKING
 * and transitions them atomically to EXIT, guaranteeing no missed records and no duplicates.
 */
public class CoreDataPushUtilityService {
    private static final String UTILITY_NAME = "CORE_DATA_PUSH_UTILITY";
    private static final String SYSTEM_USER = "SYS_CORE_PUSH";

    private final LoanApplicationDao appDao;
    private final CustomerDao customerDao;
    private final DisbursementDao disbursementDao;
    private final CoreBankingDao coreBankingDao;
    private final ApplicationHistoryDao historyDao;
    private final UtilityRunDao utilityRunDao;

    public CoreDataPushUtilityService(LoanApplicationDao appDao,
                                      CustomerDao customerDao,
                                      DisbursementDao disbursementDao,
                                      CoreBankingDao coreBankingDao,
                                      ApplicationHistoryDao historyDao,
                                      UtilityRunDao utilityRunDao) {
        this.appDao = appDao;
        this.customerDao = customerDao;
        this.disbursementDao = disbursementDao;
        this.coreBankingDao = coreBankingDao;
        this.historyDao = historyDao;
        this.utilityRunDao = utilityRunDao;
    }

    public synchronized String executeRun(boolean logWhenEmpty) {
        LocalDateTime startedAt = DateTimeUtil.currentBusinessTimestamp();
        int pushedCount = 0;

        try (Connection conn = DatabaseManager.getConnection()) {
            List<LoanApplication> candidates = appDao.findReadyForCorePush(conn);
            if (candidates.isEmpty() && !logWhenEmpty) {
                return "No pending records for Core Banking Push.";
            }

            for (LoanApplication app : candidates) {
                conn.setAutoCommit(false);
                try {
                    Optional<Customer> custOpt = customerDao.findById(conn, app.getCustomerId());
                    Optional<Disbursement> disbOpt = disbursementDao.findByApplicationId(conn, app.getApplicationId());

                    if (custOpt.isEmpty() || disbOpt.isEmpty()) {
                        conn.rollback();
                        continue;
                    }

                    Customer cust = custOpt.get();
                    Disbursement disb = disbOpt.get();
                    LocalDateTime now = DateTimeUtil.currentBusinessTimestamp();

                    CoreBankingRecord record = new CoreBankingRecord();
                    record.setCustomerId(cust.getCustomerId());
                    record.setApplicationId(app.getApplicationId());
                    record.setCustomerName(cust.getName());
                    record.setAddress(cust.getAddress());
                    record.setDob(cust.getDateOfBirth());
                    record.setKycDetails(cust.getKycDetails());
                    record.setApprovedAmount(app.getRequestedAmount());
                    record.setDisbursedAmount(disb.getAmount());
                    record.setDisbursedDate(disb.getDisbursedAt());
                    record.setPushedAt(now);

                    boolean inserted = coreBankingDao.insertIfNotExists(conn, record);
                    String oldStatus = app.getStatus().name();

                    appDao.updateStatus(conn, app.getApplicationId(), ApplicationStatus.EXIT);
                    historyDao.insert(conn, new ApplicationHistory(
                            app.getApplicationId(),
                            "CORE_BANKING_PUSH",
                            oldStatus,
                            ApplicationStatus.EXIT.name(),
                            SYSTEM_USER,
                            now,
                            inserted ? "Pushed to NG_CORE_BANKING and moved to EXIT."
                                     : "Already in NG_CORE_BANKING; moved to EXIT."));

                    conn.commit();
                    if (inserted) {
                        pushedCount++;
                    }
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(true);
                }
            }

            if (pushedCount > 0 || logWhenEmpty) {
                UtilityRun run = new UtilityRun();
                run.setUtilityName(UTILITY_NAME);
                run.setStartedAt(startedAt);
                run.setCompletedAt(DateTimeUtil.currentBusinessTimestamp());
                run.setResult("SUCCESS");
                run.setApplicationsProcessed(pushedCount);
                run.setAlertsCreated(0);
                utilityRunDao.insert(run);
            }

            return String.format("CoreDataPush Utility completed. Records pushed to NG_CORE_BANKING & moved to EXIT: %d",
                    pushedCount);
        } catch (Exception e) {
            UtilityRun run = new UtilityRun();
            run.setUtilityName(UTILITY_NAME);
            run.setStartedAt(startedAt);
            run.setCompletedAt(DateTimeUtil.currentBusinessTimestamp());
            run.setResult("FAILED");
            run.setApplicationsProcessed(pushedCount);
            run.setAlertsCreated(0);
            run.setErrorMessage(e.getMessage());
            try {
                utilityRunDao.insert(run);
            } catch (Exception ignored) {
                // Avoid masking original error
            }
            return "CoreDataPush Utility FAILED: " + e.getMessage();
        }
    }

    public List<CoreBankingRecord> listCoreBankingRecords() {
        return coreBankingDao.findAll();
    }
}
