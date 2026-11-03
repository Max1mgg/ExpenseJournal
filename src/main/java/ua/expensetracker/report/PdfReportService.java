package ua.expensetracker.report;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/** Generates PDF reports on a background ExecutorService. */
public final class PdfReportService implements AutoCloseable {
    private final ExecutorService executor;
    private final PdfReportGenerator generator;

    public PdfReportService(ExecutorService executor) {
        this(executor, new PdfReportGenerator());
    }

    public PdfReportService(ExecutorService executor, PdfReportGenerator generator) {
        this.executor = Objects.requireNonNull(executor);
        this.generator = Objects.requireNonNull(generator);
    }

    public Future<byte[]> generate(List<String> lines) {
        List<String> copy = List.copyOf(lines);
        return executor.submit(() -> generator.generate(copy));
    }

    @Override public void close() { executor.shutdown(); }
}
