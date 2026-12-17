package com.newgen.lending.util;

import com.newgen.lending.config.AppConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class DateTimeUtil {
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter COMPACT_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private DateTimeUtil() {}

    public static LocalDate currentBusinessDate() {
        return AppConfig.getInstance().getBusinessDate();
    }

    /**
     * Business timestamp combines the configured business date with current system time.
     */
    public static LocalDateTime currentBusinessTimestamp() {
        return LocalDateTime.of(currentBusinessDate(), LocalTime.now().withNano(0));
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DATE_FMT);
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "-" : dt.format(DATETIME_FMT);
    }
}
