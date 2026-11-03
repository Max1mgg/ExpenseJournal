package ua.expensetracker.structure;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import ua.expensetracker.model.Expense;

/** Binary search tree ordered by expense amount; equal amounts go to the right. */
public final class ExpenseBst {
    private Node root;
    private int size;

    public void add(Expense expense) {
        Objects.requireNonNull(expense, "expense");
        root = insert(root, expense);
        size++;
    }

    public int size() { return size; }

    public List<Expense> inOrder() {
        List<Expense> result = new ArrayList<>(size);
        traverse(root, result);
        return result;
    }

    private Node insert(Node node, Expense expense) {
        if (node == null) return new Node(expense);
        BigDecimal amount = expense.money().amount();
        if (amount.compareTo(node.expense.money().amount()) < 0) node.left = insert(node.left, expense);
        else node.right = insert(node.right, expense);
        return node;
    }

    private void traverse(Node node, List<Expense> result) {
        if (node == null) return;
        traverse(node.left, result);
        result.add(node.expense);
        traverse(node.right, result);
    }

    private static final class Node {
        private final Expense expense;
        private Node left;
        private Node right;
        private Node(Expense expense) { this.expense = expense; }
    }
}
