package ua.expensetracker.structure;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Зберігає витрати у бінарному дереві пошуку, впорядкованому за сумою. */
public final class ExpenseBst {
    private Node root;
    private int size;

    /** Додає витрату до дерева за її сумою. */
    public void add(Expense expense) {
        Objects.requireNonNull(expense, "expense");
        root = insert(root, expense);
        size++;
    }

    /** Повертає кількість доданих витрат. */
    public int size() { return size; }

    /** Повертає витрати у порядку зростання суми. */
    public List<Expense> inOrder() {
        List<Expense> result = new ArrayList<>(size);
        traverse(root, result);
        return result;
    }

    /** Вставляє витрату до відповідного піддерева за сумою. */
    private Node insert(Node node, Expense expense) {
        if (node == null) return new Node(expense);
        BigDecimal amount = expense.money().amount();
        if (amount.compareTo(node.expense.money().amount()) < 0) node.left = insert(node.left, expense);
        else node.right = insert(node.right, expense);
        return node;
    }

    /** Додає вузли дерева до списку симетричним обходом. */
    private void traverse(Node node, List<Expense> result) {
        if (node == null) return;
        traverse(node.left, result);
        result.add(node.expense);
        traverse(node.right, result);
    }

    /** Зберігає витрату та посилання на ліве й праве піддерева. */
    private static final class Node {
        private final Expense expense;
        private Node left;
        private Node right;
        /** Створює вузол дерева для заданої витрати. */
        private Node(Expense expense) { this.expense = expense; }
    }
}
