package com.newgen.lending;
import com.newgen.lending.config.AppConfig;
import com.newgen.lending.config.DatabaseManager;
import com.newgen.lending.console.ConsoleApp;
import com.newgen.lending.dao.ApplicationHistoryDao;
import com.newgen.lending.dao.CoreBankingDao;
import com.newgen.lending.dao.CustomerDao;
import com.newgen.lending.dao.DisbursementDao;
import com.newgen.lending.dao.LoanApplicationDao;
import com.newgen.lending.dao.ReportDao;
import com.newgen.lending.dao.SystemAlertDao;
import com.newgen.lending.dao.UserDao;
import com.newgen.lending.dao.UtilityRunDao;
import com.newgen.lending.service.AuthService;
import com.newgen.lending.service.CoreDataPushUtilityService;
import com.newgen.lending.service.CustomerService;
import com.newgen.lending.service.EligibilityService;
import com.newgen.lending.service.LoanApplicationService;
import com.newgen.lending.service.OverdueReviewUtilityService;
import com.newgen.lending.service.ReportService;
import com.newgen.lending.util.BackgroundScheduler;
public class Main {
    public static void main(String[] args) {
        String configPath = (args.length > 0 && !args[0].isBlank()) ? args[0] : "config/application.properties";
        AppConfig.initialize(configPath);

        if (!DatabaseManager.testConnection()) {
            System.err.println("Could not connect to MySQL database!");
            System.exit(1);
        }

        // Wire DAOs
        UserDao userDao = new UserDao();
        CustomerDao customerDao = new CustomerDao();
        LoanApplicationDao loanApplicationDao = new LoanApplicationDao();
        DisbursementDao disbursementDao = new DisbursementDao();
        ApplicationHistoryDao historyDao = new ApplicationHistoryDao();
        SystemAlertDao alertDao = new SystemAlertDao();
        UtilityRunDao utilityRunDao = new UtilityRunDao();
        CoreBankingDao coreBankingDao = new CoreBankingDao();
        ReportDao reportDao = new ReportDao();

        // Wire Services
        AuthService authService = new AuthService(userDao);
        authService.seedDefaultUsersIfEmpty();

        CustomerService customerService = new CustomerService(customerDao);
        EligibilityService eligibilityService = new EligibilityService();
        LoanApplicationService loanService = new LoanApplicationService(
                loanApplicationDao, customerDao, disbursementDao, historyDao, eligibilityService);
        ReportService reportService = new ReportService(reportDao);
        OverdueReviewUtilityService overdueUtility = new OverdueReviewUtilityService(
                loanApplicationDao, alertDao, utilityRunDao);
        CoreDataPushUtilityService corePushUtility = new CoreDataPushUtilityService(
                loanApplicationDao, customerDao, disbursementDao, coreBankingDao, historyDao, utilityRunDao);

        // Start Background Scheduled Utilities (Overdue Review + Continuous CoreDataPush)
        BackgroundScheduler scheduler = new BackgroundScheduler(overdueUtility, corePushUtility);
        scheduler.start();
        Runtime.getRuntime().addShutdownHook(new Thread(scheduler::shutdown));

        // Launch Menu-Driven Console Application
        ConsoleApp consoleApp = new ConsoleApp(
                authService, customerService, loanService, reportService, overdueUtility, corePushUtility);
        consoleApp.start();
    }
}
