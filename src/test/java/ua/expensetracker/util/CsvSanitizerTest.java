package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

/** Перевіряє захист CSV-значень, що можуть інтерпретуватися як формули. */
class CsvSanitizerTest {
    /** Перевіряє додавання апострофа до небезпечних початкових символів. */
    @Test void prefixesFormulaStartingText() {
        assertThat(CsvSanitizer.sanitize("=SUM(A1)" )).isEqualTo("'=SUM(A1)");
        assertThat(CsvSanitizer.sanitize("normal")).isEqualTo("normal");
        assertThat(CsvSanitizer.sanitize("-12.50")).isEqualTo("'-12.50");
    }
}
