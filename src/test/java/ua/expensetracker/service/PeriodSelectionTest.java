package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Перевіряє розбір вибору періоду та навігацію між його зсувами. */
class PeriodSelectionTest {
    /** Перевіряє розбір усієї історії, допустимих зсувів і некоректних параметрів. */
    @Test
    void parsesWholeHistoryAndOffsets() {
        assertThat(PeriodSelection.parse("all", null)).isEqualTo(PeriodSelection.ALL);
        assertThat(PeriodSelection.parse("week", "-2")).isEqualTo(new PeriodSelection(ChartPeriod.WEEK, -2));
        assertThat(PeriodSelection.parse("week", "5")).isEqualTo(new PeriodSelection(ChartPeriod.WEEK, 0));
        assertThat(PeriodSelection.parse("x", "abc")).isEqualTo(new PeriodSelection(ChartPeriod.MONTH, 0));
        assertThat(PeriodSelection.parse("day", "-5000").offset()).isEqualTo(-1200);
    }

    /** Перевіряє переходи до попереднього й наступного періодів та межі навігації. */
    @Test
    void previousAndNextNavigateWithoutGoingForwardFromCurrentOrAll() {
        PeriodSelection selection = new PeriodSelection(ChartPeriod.WEEK, -2);

        assertThat(selection.hasNext()).isTrue();
        assertThat(selection.previous()).isEqualTo(new PeriodSelection(ChartPeriod.WEEK, -3));
        assertThat(selection.next()).isEqualTo(new PeriodSelection(ChartPeriod.WEEK, -1));
        assertThat(selection.next().next()).isEqualTo(new PeriodSelection(ChartPeriod.WEEK, 0));
        assertThat(selection.next().next().hasNext()).isFalse();
        assertThat(PeriodSelection.ALL.previous()).isSameAs(PeriodSelection.ALL);
        assertThat(PeriodSelection.ALL.next()).isSameAs(PeriodSelection.ALL);
    }

    /** Перевіряє ключ вибору та межі поточного й попереднього періодів. */
    @Test
    void exposesCurrentAndPreviousRangesAndStableKey() {
        LocalDate today = LocalDate.of(2026, 1, 1);
        PeriodSelection selection = PeriodSelection.parse("week", "-1");

        assertThat(selection.key()).isEqualTo("week");
        assertThat(selection.range(today)).isEqualTo(new DateRange(
                LocalDate.of(2025, 12, 22), LocalDate.of(2025, 12, 28)));
        assertThat(selection.previousRange(today)).isEqualTo(new DateRange(
                LocalDate.of(2025, 12, 15), LocalDate.of(2025, 12, 21)));
        assertThat(PeriodSelection.ALL.key()).isEqualTo("all");
        assertThat(PeriodSelection.ALL.range(today)).isNull();
    }
}