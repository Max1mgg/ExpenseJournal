package ua.expensetracker.report;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/** Генерує PDF-звіти у фоновому потоці та керує його виконавцем. */
public final class PdfReportService implements AutoCloseable {
    private final ExecutorService executor;
    private final PdfReportGenerator generator;

    /** Створює сервіс із заданим виконавцем і стандартним генератором PDF. */
    public PdfReportService(ExecutorService executor) {
        this(executor, new PdfReportGenerator());
    }

    /** Створює сервіс із заданими виконавцем і генератором PDF. */
    public PdfReportService(ExecutorService executor, PdfReportGenerator generator) {
        this.executor = Objects.requireNonNull(executor);
        this.generator = Objects.requireNonNull(generator);
    }

    /** Передає копію рядків генератору PDF для асинхронного виконання. */
    public Future<byte[]> generate(List<String> lines) {
        List<String> copy = List.copyOf(lines);
        return executor.submit(() -> generator.generate(copy));
    }

    /** Завершує приймання нових завдань фоновим виконавцем. */
    @Override public void close() { executor.shutdown(); }
}
