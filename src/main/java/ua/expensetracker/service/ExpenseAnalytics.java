package ua.expensetracker.service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.math.RoundingMode;

import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;

/** Обчислює зведення витрат потоками, не поєднуючи суми в різних валютах. */
public final class ExpenseAnalytics {
    /** Створює аналітичний сервіс без додаткового стану. */
    public ExpenseAnalytics() { }

    /** Групує підтверджені витрати за категорією та валютою й обчислює їхні частки. */
    public List<CategoryTotal> sumByCategory(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        Map<CategoryCurrency, BigDecimal> totals = expenses.stream()
                .filter(expense -> expense.status() == ExpenseStatus.CONFIRMED)
                .collect(Collectors.groupingBy(
                        expense -> new CategoryCurrency(expense.category().id(), expense.category().name(),
                                expense.money().currency()),
                        Collectors.reducing(BigDecimal.ZERO, expense -> expense.money().amount(), BigDecimal::add)));
        Map<Currency, BigDecimal> currencyTotals = new HashMap<>();
        totals.forEach((key, amount) -> currencyTotals.merge(key.currency(), amount, BigDecimal::add));
        Map<CategoryCurrency, Long> counts = expenses.stream()
                .filter(expense -> expense.status() == ExpenseStatus.CONFIRMED)
                .collect(Collectors.groupingBy(expense -> new CategoryCurrency(expense.category().id(),
                        expense.category().name(), expense.money().currency()), Collectors.counting()));
        return totals.entrySet().stream()
                .map(entry -> new CategoryTotal(entry.getKey().categoryId(), entry.getKey().categoryName(),
                        entry.getKey().currency(), entry.getValue(), entry.getValue().multiply(BigDecimal.valueOf(100))
                        .divide(currencyTotals.get(entry.getKey().currency()), 2, RoundingMode.HALF_UP),
                        counts.getOrDefault(entry.getKey(), 0L)))
                .sorted(Comparator.comparing(CategoryTotal::amount).reversed())
                .toList();
    }

    /** Підсумовує підтверджені витрати вибраної валюти в заданому проміжку або за всю історію. */
    public CategoryBreakdown categoryBreakdown(List<Expense> expenses, DateRange range, Currency currency) {
        Objects.requireNonNull(expenses, "expenses");
        Objects.requireNonNull(currency, "currency");
        Map<CategoryKey, BigDecimal> totalsByCategory = expenses.stream()
                .filter(expense -> expense.status() == ExpenseStatus.CONFIRMED)
                .filter(expense -> range == null || range.contains(expense.date()))
                .filter(expense -> currency.equals(expense.money().currency()))
                .collect(Collectors.groupingBy(expense -> new CategoryKey(expense.category().id(), expense.category().name()),
                        Collectors.reducing(BigDecimal.ZERO, expense -> expense.money().amount(), BigDecimal::add)));
        List<CategoryAmount> sorted = totalsByCategory.entrySet().stream()
                .map(entry -> new CategoryAmount(entry.getKey().id(), entry.getKey().name(), entry.getValue()))
                .sorted(Comparator.comparing(CategoryAmount::amount).reversed()
                        .thenComparing(CategoryAmount::name).thenComparing(CategoryAmount::id, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();
        BigDecimal total = sorted.stream().map(CategoryAmount::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sorted.isEmpty()) return new CategoryBreakdown(BigDecimal.ZERO, List.of());

        List<CategoryAmount> limited = sorted;
        if (sorted.size() > 8) {
            List<CategoryAmount> top = new ArrayList<>(sorted.subList(0, 7));
            BigDecimal rest = sorted.subList(7, sorted.size()).stream().map(CategoryAmount::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            top.add(new CategoryAmount(null, "Інші", rest));
            limited = List.copyOf(top);
        }
        return new CategoryBreakdown(total, largestRemainderShares(limited, total));
    }

    /** Обчислює суму, кількість, середньоденне значення та зміну для вибраного періоду. */
    public PeriodSummary summarize(List<Expense> expenses, Currency currency, DateRange range,
                                   DateRange previousRange, LocalDate today) {
        Objects.requireNonNull(expenses, "expenses");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(today, "today");
        List<Expense> confirmed = expenses.stream()
                .filter(expense -> expense.status() == ExpenseStatus.CONFIRMED && currency.equals(expense.money().currency()))
                .toList();
        List<Expense> inRange = confirmed.stream().filter(expense -> range == null || range.contains(expense.date())).toList();
        BigDecimal total = sum(inRange);
        LocalDate from = range != null ? range.from()
                : inRange.stream().map(Expense::date).min(Comparator.naturalOrder()).orElse(today);
        LocalDate to = range != null && range.to().isBefore(today) ? range.to() : today;
        long days = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1);
        BigDecimal average = total.divide(BigDecimal.valueOf(days), 2, RoundingMode.HALF_UP);
        BigDecimal change = null;
        if (previousRange != null) {
            BigDecimal previous = sum(confirmed.stream().filter(expense -> previousRange.contains(expense.date())).toList());
            if (previous.signum() > 0) {
                change = total.subtract(previous).multiply(BigDecimal.valueOf(100))
                        .divide(previous, 1, RoundingMode.HALF_UP);
            }
        }
        return new PeriodSummary(total, inRange.size(), average, change);
    }

    /** Підсумовує грошові суми переданих витрат. */
    private static BigDecimal sum(List<Expense> list) {
        return list.stream().map(expense -> expense.money().amount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Розподіляє частки категорій із точністю до сотих відсотка методом найбільших остач. */
    private static List<Slice> largestRemainderShares(List<CategoryAmount> categories, BigDecimal total) {
        BigDecimal hundred = BigDecimal.valueOf(10_000);
        List<ShareRemainder> shares = new ArrayList<>(categories.size());
        int allocated = 0;
        for (int index = 0; index < categories.size(); index++) {
            CategoryAmount category = categories.get(index);
            BigDecimal numerator = category.amount().multiply(hundred);
            int points = numerator.divideToIntegralValue(total).intValueExact();
            BigDecimal remainder = numerator.remainder(total);
            shares.add(new ShareRemainder(index, points, remainder));
            allocated += points;
        }
        int remaining = 10_000 - allocated;
        shares.stream().sorted(Comparator.comparing(ShareRemainder::remainder).reversed()
                        .thenComparingInt(ShareRemainder::index))
                .limit(remaining).forEach(share -> share.points(share.points() + 1));
        int[] byIndex = new int[categories.size()];
        shares.forEach(share -> byIndex[share.index()] = share.points());
        List<Slice> result = new ArrayList<>(categories.size());
        for (int index = 0; index < categories.size(); index++) {
            CategoryAmount category = categories.get(index);
            result.add(new Slice(category.id(), category.name(), category.amount(),
                    BigDecimal.valueOf(byIndex[index]).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY)));
        }
        return List.copyOf(result);
    }

    /** Зберігає ключ групування за категорією та валютою. */
    private record CategoryCurrency(Long categoryId, String categoryName, Currency currency) { }

    /** Зберігає ідентифікатор і назву категорії для групування сум. */
    private record CategoryKey(Long id, String name) { }
    /** Зберігає назву, ідентифікатор і суму категорії. */
    private record CategoryAmount(Long id, String name, BigDecimal amount) { }

    /** Зберігає проміжні дані для точного розподілу відсоткових часток. */
    private static final class ShareRemainder {
        private final int index;
        private int points;
        private final BigDecimal remainder;
        /** Створює проміжну частку категорії з її індексом і остачею. */
        private ShareRemainder(int index, int points, BigDecimal remainder) {
            this.index = index; this.points = points; this.remainder = remainder;
        }
        /** Повертає початковий індекс категорії. */
        int index() { return index; }
        /** Повертає кількість виділених часток відсотка. */
        int points() { return points; }
        /** Оновлює кількість виділених часток відсотка. */
        void points(int value) { points = value; }
        /** Повертає залишок після цілочисельного розподілу частки. */
        BigDecimal remainder() { return remainder; }
    }

    /** Містить загальну суму витрат і частки за категоріями. */
    public record CategoryBreakdown(BigDecimal total, List<Slice> slices) {
        /** Перевіряє суму та робить список часток незмінним. */
        public CategoryBreakdown {
            Objects.requireNonNull(total, "total");
            slices = List.copyOf(slices);
        }
    }
    /** Містить підсумкові показники витрат за вибраний період. */
    public record PeriodSummary(BigDecimal total, long count, BigDecimal dailyAverage, BigDecimal changePercent) { }
    /** Містить суму та відсоткову частку однієї категорії. */
    public record Slice(Long categoryId, String name, BigDecimal amount, BigDecimal sharePercent) { }

    /** Містить підсумок і частку категорії для конкретної валюти. */
    public record CategoryTotal(Long categoryId, String categoryName, Currency currency, BigDecimal amount,
                                BigDecimal sharePercent, long count) { }
}
