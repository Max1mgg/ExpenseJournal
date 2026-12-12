package ua.expensetracker.lab.jvm;

import java.util.ArrayList;
import java.util.List;

/** Запускає контрольовані демонстрації помилок JVM лише за явно вибраним режимом. */
public final class JvmFailureDemo {
    private static final List<byte[]> RETAINED = new ArrayList<>();
    private static final List<LeakyOwner> RETAINED_OWNERS = new ArrayList<>();

    /** Забороняє створювати екземпляри класу зі статичними сценаріями. */
    private JvmFailureDemo() { }

    /** Перевіряє режим запуску та виконує відповідну демонстрацію помилки JVM. */
    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("Choose one mode: leak, inner, oom, stack");
        }
        switch (args[0]) {
            case "leak" -> leakUntilOutOfMemory();
            case "inner" -> new JvmFailureDemo().leakThroughInnerClass();
            case "oom" -> allocateUntilOutOfMemory();
            case "stack" -> overflowStack(0);
            default -> throw new IllegalArgumentException("Unknown mode: " + args[0]);
        }
    }

    /** Утримує нові масиви в пам’яті до вичерпання heap. */
    private static void leakUntilOutOfMemory() {
        while (true) RETAINED.add(new byte[1024 * 1024]);
    }

    /** Тимчасово виділяє масиви до перехоплення помилки нестачі пам’яті. */
    private static void allocateUntilOutOfMemory() {
        List<byte[]> temporary = new ArrayList<>();
        try {
            while (true) temporary.add(new byte[1024 * 1024]);
        } catch (OutOfMemoryError expected) {
            System.err.println("Expected OOM after retaining " + temporary.size() + " MiB");
        }
    }

    /** Утримує екземпляри внутрішнього класу, що посилаються на зовнішній об’єкт. */
    private void leakThroughInnerClass() {
        while (true) RETAINED_OWNERS.add(new LeakyOwner());
    }

    /** Рекурсивно викликає метод до переповнення стека. */
    private static int overflowStack(int depth) {
        return 1 + overflowStack(depth + 1);
    }

    /** Зберігає масив даних і неявне посилання на екземпляр зовнішнього класу. */
    private final class LeakyOwner {
        @SuppressWarnings("unused")
        private final byte[] payload = new byte[1024 * 1024];
    }
}
