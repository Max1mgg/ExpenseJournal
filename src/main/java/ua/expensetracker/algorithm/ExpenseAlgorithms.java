package ua.expensetracker.algorithm;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Містить навчальні алгоритми сортування та пошуку витрат. */
public final class ExpenseAlgorithms {
    /** Забороняє створювати екземпляри класу зі статичними алгоритмами. */
    private ExpenseAlgorithms() { }

    /** Сортує витрати за датою алгоритмом злиття зі збереженням початкового порядку при рівності. */
    public static List<Expense> mergeSortByDate(List<Expense> expenses) {
        Objects.requireNonNull(expenses, "expenses");
        if (expenses.size() < 2) return new ArrayList<>(expenses);
        int middle = expenses.size() / 2;
        List<Expense> left = mergeSortByDate(expenses.subList(0, middle));
        List<Expense> right = mergeSortByDate(expenses.subList(middle, expenses.size()));
        return merge(left, right);
    }

    /** Об’єднує дві впорядковані за датою частини списку. */
    private static List<Expense> merge(List<Expense> left, List<Expense> right) {
        List<Expense> result = new ArrayList<>(left.size() + right.size());
        int leftIndex = 0;
        int rightIndex = 0;
        while (leftIndex < left.size() && rightIndex < right.size()) {
            if (!left.get(leftIndex).date().isAfter(right.get(rightIndex).date())) {
                result.add(left.get(leftIndex++));
            } else {
                result.add(right.get(rightIndex++));
            }
        }
        result.addAll(left.subList(leftIndex, left.size()));
        result.addAll(right.subList(rightIndex, right.size()));
        return result;
    }

    /** Повертає копію витрат, відсортовану за сумою зростанням. */
    public static List<Expense> sortByAmount(List<Expense> expenses) {
        List<Expense> sorted = new ArrayList<>(Objects.requireNonNull(expenses, "expenses"));
        sorted.sort((first, second) -> first.money().amount().compareTo(second.money().amount()));
        return sorted;
    }

    /** Знаходить суму бінарним пошуком у списку, попередньо відсортованому за сумою. */
    public static int binarySearchAmount(List<Expense> sorted, BigDecimal amount) {
        Objects.requireNonNull(sorted, "sorted");
        Objects.requireNonNull(amount, "amount");
        int low = 0;
        int high = sorted.size() - 1;
        while (low <= high) {
            int middle = low + (high - low) / 2;
            int comparison = sorted.get(middle).money().amount().compareTo(amount);
            if (comparison == 0) return middle;
            if (comparison < 0) low = middle + 1;
            else high = middle - 1;
        }
        return -1;
    }
}
