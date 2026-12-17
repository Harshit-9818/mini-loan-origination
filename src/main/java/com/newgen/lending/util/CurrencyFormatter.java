package com.newgen.lending.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Formats INR amounts strictly in Indian numbering format: ##,##,###,###.##
 * Example: 100000 -> 1,00,000.00 ; 8884.88 -> 8,884.88 ; 12500000.5 -> 1,25,00,000.50
 */
public final class CurrencyFormatter {
    private CurrencyFormatter() {}

    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        BigDecimal scaled = amount.setScale(2, RoundingMode.HALF_UP);
        boolean negative = scaled.signum() < 0;
        String plain = scaled.abs().toPlainString();

        int dotIndex = plain.indexOf('.');
        String intPart = dotIndex >= 0 ? plain.substring(0, dotIndex) : plain;
        String decPart = dotIndex >= 0 ? plain.substring(dotIndex) : ".00";

        String formattedInt = formatIndianInteger(intPart);
        return (negative ? "-" : "") + formattedInt + decPart;
    }

    public static String formatInr(BigDecimal amount) {
        return "INR " + format(amount);
    }

    private static String formatIndianInteger(String digits) {
        int len = digits.length();
        if (len <= 3) {
            return digits;
        }
        String lastThree = digits.substring(len - 3);
        String remaining = digits.substring(0, len - 3);

        StringBuilder sb = new StringBuilder();
        int remLen = remaining.length();
        int firstGroup = remLen % 2 == 0 ? 2 : 1;
        sb.append(remaining, 0, firstGroup);
        for (int i = firstGroup; i < remLen; i += 2) {
            sb.append(',').append(remaining, i, i + 2);
        }
        sb.append(',').append(lastThree);
        return sb.toString();
    }
}
