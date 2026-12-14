package com.adap.common;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 查询日期参数归一化：将 2026-12-01 补全为完整时间，保证 MySQL / H2 行为一致
 */
public final class DateUtil {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private DateUtil() {
    }

    public static String startOfDay(String date) {
        if (date == null || date.trim().isEmpty()) {
            return null;
        }
        String d = date.trim();
        return d.length() == 10 ? d + " 00:00:00" : d;
    }

    public static String endOfDay(String date) {
        if (date == null || date.trim().isEmpty()) {
            return null;
        }
        String d = date.trim();
        return d.length() == 10 ? d + " 23:59:59" : d;
    }

    /** N 天前的零点，用于趋势统计 */
    public static String daysAgoStart(int days) {
        return LocalDate.now().minusDays(days - 1L).atStartOfDay()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public static String dayKey(String text) {
        return text == null || text.length() < 10 ? "" : text.substring(5, 10);
    }
}
