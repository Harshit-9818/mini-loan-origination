package com.newgen.lending.util;

import com.newgen.lending.config.AppConfig;
import com.newgen.lending.exception.LendingException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public final class CsvExporter {
    private CsvExporter() {}

    public static String exportPendingReviews(LocalDate businessDate, List<String[]> rows) {
        try {
            Path dir = Path.of(AppConfig.getInstance().getReportsOutputDir());
            Files.createDirectories(dir);

            String fileName = "pending_reviews_" + businessDate.format(DateTimeUtil.COMPACT_DATE_FMT) + ".csv";
            Path filePath = dir.resolve(fileName);

            try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
                writer.write("ApplicationNumber,CustomerName,Product,BranchCode,RequestedAmount,SubmittedAt,DaysWaiting,OverdueFlag");
                writer.newLine();
                for (String[] row : rows) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) sb.append(',');
                        sb.append(escapeCsv(row[i]));
                    }
                    writer.write(sb.toString());
                    writer.newLine();
                }
            }
            return filePath.toString();
        } catch (IOException e) {
            throw new LendingException("Failed to export pending reviews CSV.", e);
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
