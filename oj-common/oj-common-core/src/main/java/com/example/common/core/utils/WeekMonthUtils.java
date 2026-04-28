package com.example.common.core.utils;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;

/**
 * 周/月 ID 计算工具类
 * <p>
 * 统一提供 computeWeekId() / computeMonthId() 方法，避免在多个模块中重复实现。
 */
public final class WeekMonthUtils {

    private WeekMonthUtils() {
        // 工具类禁止实例化
    }

    /**
     * 计算当前周 ID（格式：year * 100 + weekOfYear，如 202630 表示 2026 年第 30 周）
     */
    public static int computeWeekId() {
        LocalDate now = LocalDate.now();
        WeekFields weekFields = WeekFields.ISO;
        int weekOfYear = now.get(weekFields.weekOfWeekBasedYear());
        int year = now.get(weekFields.weekBasedYear());
        return year * 100 + weekOfYear;
    }

    /**
     * 计算上一周的周 ID（正确处理跨年边界）
     */
    public static int computePrevWeekId() {
        LocalDate prevWeek = LocalDate.now().minusWeeks(1);
        WeekFields weekFields = WeekFields.ISO;
        int weekOfYear = prevWeek.get(weekFields.weekOfWeekBasedYear());
        int year = prevWeek.get(weekFields.weekBasedYear());
        return year * 100 + weekOfYear;
    }

    /**
     * 计算当前月 ID（格式：year * 100 + month，如 202607 表示 2026 年 7 月）
     */
    public static int computeMonthId() {
        YearMonth ym = YearMonth.now();
        return ym.getYear() * 100 + ym.getMonthValue();
    }

    /**
     * 计算上一个月的月 ID（正确处理跨年边界）
     */
    public static int computePrevMonthId() {
        YearMonth prev = YearMonth.now().minusMonths(1);
        return prev.getYear() * 100 + prev.getMonthValue();
    }
}
