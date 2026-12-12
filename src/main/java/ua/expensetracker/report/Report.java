package ua.expensetracker.report;

import java.util.List;
import ua.expensetracker.model.Expense;

/** Визначає джерело витрат і спосіб їхнього представлення у звіті. */
public interface Report {
    /** Повертає витрати, які містить звіт. */
    List<Expense> expenses();
    /** Формує текстове представлення звіту. */
    String render();
}
