package ua.expensetracker.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.util.CsvSanitizer;

/** Записує резервну копію витрат у переносимому форматі CSV. */
public final class BackupService {
    /** Створює UTF-8 CSV-файл із переданими витратами. */
    public void writeExpenses(Path path, List<Expense> expenses) throws IOException {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(expenses, "expenses");
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        String rows = expenses.stream().map(this::csvRow).collect(Collectors.joining(System.lineSeparator()));
        String content = "id,date,amount,currency,category" + System.lineSeparator() + rows + System.lineSeparator();
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    /** Формує CSV-рядок для однієї витрати. */
    private String csvRow(Expense expense) {
        return expense.id() + "," + expense.date() + "," + expense.money().amount().toPlainString() + ","
                + expense.money().currency().getCurrencyCode() + "," + quote(CsvSanitizer.sanitize(expense.category().name()));
    }

    /** Обрамляє значення лапками та подвоює внутрішні лапки, якщо це потрібно CSV. */
    private String quote(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
