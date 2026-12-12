package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Перевіряє обчислення, зсуви та розбір календарних періодів. */
class ChartPeriodTest {
    /** Перевіряє включні межі дня та ISO-тижня. */
    @Test
    void dayAndIsoWeekRangesUseInclusiveCalendarBoundaries() {
        LocalDate monday = LocalDate.of(2024, 1, 1);
        LocalDate sunday = LocalDate.of(2024, 1, 7);

        assertThat(ChartPeriod.DAY.range(monday)).isEqualTo(new DateRange(monday, monday));
        assertThat(ChartPeriod.WEEK.range(monday)).isEqualTo(new DateRange(monday, sunday));
        assertThat(ChartPeriod.WEEK.range(sunday)).isEqualTo(new DateRange(monday, sunday));
    }

    /** Перевіряє межі місяця високосного року та завершення календарного року. */
    @Test
    void monthAndYearRangesHandleLeapYearsAndYearEnds() {
        LocalDate leapDay = LocalDate.of(2028, 2, 29);
        assertThat(ChartPeriod.MONTH.range(leapDay)).isEqualTo(new DateRange(
                LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)));
        assertThat(ChartPeriod.YEAR.range(leapDay)).isEqualTo(new DateRange(
                LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31)));

        LocalDate december31 = LocalDate.of(2024, 12, 31);
        assertThat(ChartPeriod.MONTH.range(december31)).isEqualTo(new DateRange(
                LocalDate.of(2024, 12, 1), december31));
        assertThat(ChartPeriod.YEAR.range(december31)).isEqualTo(new DateRange(
                LocalDate.of(2024, 1, 1), december31));
    }

    /** Перевіряє, що ISO-тиждень правильно перетинає межі місяця та року. */
    @Test
    void isoWeekCanCrossMonthAndYearBoundaries() {
        LocalDate january1 = LocalDate.of(2021, 1, 1);
        assertThat(ChartPeriod.WEEK.range(january1)).isEqualTo(new DateRange(
                LocalDate.of(2020, 12, 28), LocalDate.of(2021, 1, 3)));
        assertThat(ChartPeriod.WEEK.range(LocalDate.of(2024, 12, 31))).isEqualTo(new DateRange(
                LocalDate.of(2024, 12, 30), LocalDate.of(2025, 1, 5)));
    }

    /** Перевіряє зсув попередніх днів, тижнів, місяців і років через межу року. */
    @Test
    void previousRangesShiftDaysWeeksMonthsAndYearsAcrossYearBoundaries() {
        LocalDate today = LocalDate.of(2026, 1, 1);

        assertThat(ChartPeriod.DAY.range(today, -1)).isEqualTo(new DateRange(
                LocalDate.of(2025, 12, 31), LocalDate.of(2025, 12, 31)));
        assertThat(ChartPeriod.WEEK.range(today, -1)).isEqualTo(new DateRange(
                LocalDate.of(2025, 12, 22), LocalDate.of(2025, 12, 28)));
        assertThat(ChartPeriod.MONTH.range(today, -1)).isEqualTo(new DateRange(
                LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 31)));
        assertThat(ChartPeriod.YEAR.range(today, -1)).isEqualTo(new DateRange(
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)));
    }

    /** Перевіряє межі лютого високосного року після зсуву з березня. */
    @Test
    void shiftedMonthRetainsLeapDayBoundaries() {
        LocalDate march = LocalDate.of(2028, 3, 10);

        assertThat(ChartPeriod.MONTH.range(march, -1)).isEqualTo(new DateRange(
                LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)));
    }

    /** Перевіряє розбір підтримуваних періодів і типовий період місяця. */
    @Test
    void parsesSupportedValuesAndDefaultsToMonth() {
        assertThat(ChartPeriod.parse("day")).isEqualTo(ChartPeriod.DAY);
        assertThat(ChartPeriod.parse("week")).isEqualTo(ChartPeriod.WEEK);
        assertThat(ChartPeriod.parse("MONTH")).isEqualTo(ChartPeriod.MONTH);
        assertThat(ChartPeriod.parse("year")).isEqualTo(ChartPeriod.YEAR);
        assertThat(ChartPeriod.parse(null)).isEqualTo(ChartPeriod.MONTH);
        assertThat(ChartPeriod.parse("unknown")).isEqualTo(ChartPeriod.MONTH);
    }
}
