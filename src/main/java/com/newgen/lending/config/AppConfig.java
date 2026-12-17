package com.newgen.lending.config;

import com.newgen.lending.exception.LendingException;
import com.newgen.lending.model.ProductRule;
import com.newgen.lending.model.ProductType;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

public class AppConfig {
    private static AppConfig instance;

    private final Properties properties = new Properties();
    private final Map<ProductType, ProductRule> productRules = new EnumMap<>(ProductType.class);

    private String dbUrl;
    private String dbUsername;
    private String dbPassword;

    private LocalDate businessDate;
    private int minAge;
    private int maxAge;
    private BigDecimal maxFoirPercentage;
    private int overdueDaysThreshold;

    private LocalTime overdueDailyTime;
    private int coreDataPushIntervalSeconds;

    private String reportsOutputDir;
    private String formsOutputDir;

    private AppConfig(String configPath) {
        load(configPath);
    }

    public static synchronized AppConfig initialize(String configPath) {
        instance = new AppConfig(configPath);
        return instance;
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig("config/application.properties");
        }
        return instance;
    }

    private void load(String configPath) {
        Path path = Path.of(configPath);
        if (Files.exists(path)) {
            try (InputStream in = new FileInputStream(path.toFile())) {
                properties.load(in);
            } catch (IOException e) {
                throw new LendingException("Failed to load configuration from " + configPath, e);
            }
        } else {
            // Fallback defaults if config file is missing
            setDefaults();
        }

        this.dbUrl = properties.getProperty("db.url", "jdbc:mysql://localhost:3306/loan_origination_db");
        this.dbUsername = properties.getProperty("db.username", "root");
        this.dbPassword = properties.getProperty("db.password", "Harshit@2804");

        String configuredDate = properties.getProperty("business.date", "").trim();
        this.businessDate = configuredDate.isEmpty() ? LocalDate.now() : LocalDate.parse(configuredDate);

        this.minAge = Integer.parseInt(properties.getProperty("eligibility.age.min", "21").trim());
        this.maxAge = Integer.parseInt(properties.getProperty("eligibility.age.max", "60").trim());
        this.maxFoirPercentage = new BigDecimal(properties.getProperty("eligibility.foir.max", "50.00").trim());
        this.overdueDaysThreshold = Integer.parseInt(properties.getProperty("review.overdue.days", "2").trim());

        this.overdueDailyTime = LocalTime.parse(properties.getProperty("utility.overdue.daily.time", "23:00").trim());
        this.coreDataPushIntervalSeconds = Integer.parseInt(
                properties.getProperty("utility.coredatapush.interval.seconds", "30").trim());

        this.reportsOutputDir = properties.getProperty("output.reports.dir", "output/reports").trim();
        this.formsOutputDir = properties.getProperty("output.forms.dir", "output/application_forms").trim();

        loadProductRule(ProductType.PERSONAL,
                "50000", "500000", "12", "60", "20000", "12.00", "true");
        loadProductRule(ProductType.EDUCATION,
                "100000", "1000000", "12", "84", "15000", "10.00", "false");
    }

    private void setDefaults() {
        properties.setProperty("db.url",
                "jdbc:mysql://localhost:3306/loan_origination_db");
        properties.setProperty("db.username", "root");
        properties.setProperty("db.password", "Harshit@2804");
    }

    private void loadProductRule(ProductType type,
                                 String defMinAmt, String defMaxAmt,
                                 String defMinTen, String defMaxTen,
                                 String defMinInc, String defRate,
                                 String defCoBorrower) {
        String prefix = "product." + type.name() + ".";
        ProductRule rule = new ProductRule(
                type,
                new BigDecimal(properties.getProperty(prefix + "minAmount", defMinAmt).trim()),
                new BigDecimal(properties.getProperty(prefix + "maxAmount", defMaxAmt).trim()),
                Integer.parseInt(properties.getProperty(prefix + "minTenure", defMinTen).trim()),
                Integer.parseInt(properties.getProperty(prefix + "maxTenure", defMaxTen).trim()),
                new BigDecimal(properties.getProperty(prefix + "minMonthlyIncome", defMinInc).trim()),
                new BigDecimal(properties.getProperty(prefix + "annualInterestRate", defRate).trim()),
                Boolean.parseBoolean(properties.getProperty(prefix + "coBorrowerAllowed", defCoBorrower).trim())
        );
        productRules.put(type, rule);
    }

    public String getDbUrl() { return dbUrl; }
    public String getDbUsername() { return dbUsername; }
    public String getDbPassword() { return dbPassword; }

    public synchronized LocalDate getBusinessDate() { return businessDate; }
    public synchronized void setBusinessDate(LocalDate businessDate) { this.businessDate = businessDate; }

    public int getMinAge() { return minAge; }
    public int getMaxAge() { return maxAge; }
    public BigDecimal getMaxFoirPercentage() { return maxFoirPercentage; }
    public int getOverdueDaysThreshold() { return overdueDaysThreshold; }

    public LocalTime getOverdueDailyTime() { return overdueDailyTime; }
    public int getCoreDataPushIntervalSeconds() { return coreDataPushIntervalSeconds; }

    public String getReportsOutputDir() { return reportsOutputDir; }
    public String getFormsOutputDir() { return formsOutputDir; }

    public ProductRule getProductRule(ProductType type) {
        ProductRule rule = productRules.get(type);
        if (rule == null) {
            throw new LendingException("No configuration found for product: " + type);
        }
        return rule;
    }

    public Map<ProductType, ProductRule> getAllProductRules() {
        return productRules;
    }
}
