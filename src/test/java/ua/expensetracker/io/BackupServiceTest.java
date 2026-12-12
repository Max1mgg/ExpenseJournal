package ua.expensetracker.io;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;

/** Перевіряє формування резервного CSV-файлу з витратами. */
class BackupServiceTest {
    @TempDir Path directory;

    /** Переконується, що резервна копія створюється з екранованою категорією та сумою. */
    @Test
    void writesCsvBackupUsingNio() throws Exception {
        Expense expense = Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal("12.50"), Currency.getInstance("UAH")))
                .date(LocalDate.of(2026, 1, 1)).category(new Category(1L, 1L, null, "Їжа, кафе")).build();
        Path backup = directory.resolve("expenses.csv");

        new BackupService().writeExpenses(backup, List.of(expense));

        assertThat(Files.readString(backup)).contains("\"Їжа, кафе\"").contains("12.50");
    }
}
