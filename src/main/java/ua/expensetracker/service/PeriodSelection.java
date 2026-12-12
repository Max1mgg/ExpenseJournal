package ua.expensetracker.service;

import java.time.LocalDate;

/** Зберігає вибраний період і його зсув, а відсутній період означає всю історію. */
public record PeriodSelection(ChartPeriod period, int offset) {
    public static final PeriodSelection ALL = new PeriodSelection(null, 0);

    /** Обмежує зсув попередніми періодами або скидає його для всієї історії. */
    public PeriodSelection {
        offset = period == null ? 0 : Math.max(-1200, Math.min(0, offset));
    }

    /** Розбирає тип періоду та безпечно обмежує значення зсуву. */
    public static PeriodSelection parse(String period, String offset) {
        if ("all".equalsIgnoreCase(period)) return ALL;
        int shift = 0;
        try { shift = offset == null ? 0 : Integer.parseInt(offset.trim()); } catch (NumberFormatException ignored) { }
        return new PeriodSelection(ChartPeriod.parse(period), shift);
    }

    /** Показує, чи вибрана вся історія. */
    public boolean all() { return period == null; }
    /** Повертає параметр для посилань або запитів. */
    public String key() { return period == null ? "all" : period.parameter(); }
    /** Повертає межі вибраного періоду або null для всієї історії. */
    public DateRange range(LocalDate today) { return period == null ? null : period.range(today, offset); }
    /** Повертає межі попереднього періоду або null для всієї історії. */
    public DateRange previousRange(LocalDate today) { return period == null ? null : period.range(today, offset - 1); }
    /** Створює вибір попереднього періоду. */
    public PeriodSelection previous() { return period == null ? this : new PeriodSelection(period, offset - 1); }
    /** Створює вибір наступного періоду, не виходячи за поточний. */
    public PeriodSelection next() { return period == null ? this : new PeriodSelection(period, offset + 1); }
    /** Показує, чи доступний перехід до наступнішого періоду. */
    public boolean hasNext() { return period != null && offset < 0; }
}