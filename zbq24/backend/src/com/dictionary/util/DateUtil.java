package com.dictionary.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * 日期工具类
 */
public class DateUtil {

    private static final String DEFAULT_FORMAT = "yyyy-MM-dd HH:mm:ss";
    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final String FILE_NAME_FORMAT = "yyyyMMdd_HHmmss";

    private DateUtil() {}

    public static String now() {
        return format(new Date(), DEFAULT_FORMAT);
    }

    public static String today() {
        return format(new Date(), DATE_FORMAT);
    }

    public static String fileTimestamp() {
        return format(new Date(), FILE_NAME_FORMAT);
    }

    public static String format(Date date, String pattern) {
        if (date == null || pattern == null) return "";
        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        return sdf.format(date);
    }

    /**
     * 获取本周的起始日期（周一）
     */
    public static Date getWeekStart() {
        Calendar cal = Calendar.getInstance();
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /**
     * 获取本月的起始日期
     */
    public static Date getMonthStart() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /**
     * 判断指定日期是否在给定起始日期之后
     */
    public static boolean isAfter(String dateStr, Date start) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DEFAULT_FORMAT);
            Date date = sdf.parse(dateStr);
            return date != null && !date.before(start);
        } catch (Exception e) {
            return false;
        }
    }
}
