package ua.expensetracker.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

/** Перевіряє багатосторінкову генерацію PDF та фонове виконання звіту. */
class PdfReportServiceTest {
    /** Переконується, що великий список рядків створює кілька сторінок PDF. */
    @Test
    void generatorCreatesMoreThanOnePageForTwoHundredLinesAndAcceptsNewlines() throws Exception {
        List<String> lines = java.util.stream.IntStream.range(0, 200)
                .mapToObj(i -> "Line " + i + "\r\ncontinued").toList();
        byte[] pdf = new PdfReportGenerator().generate(lines);
        try (var document = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
        }
    }

    /** Перевіряє створення PDF-файлу через фоновий виконавець. */
    @Test
    void createsPdfOnBackgroundExecutor() throws Exception {
        try (PdfReportService service = new PdfReportService(Executors.newSingleThreadExecutor())) {
            byte[] pdf = service.generate(List.of("Monthly report", "Total: 10.00")).get();
            assertThat(new String(pdf, java.nio.charset.StandardCharsets.ISO_8859_1)).startsWith("%PDF-");
        }
    }
}
