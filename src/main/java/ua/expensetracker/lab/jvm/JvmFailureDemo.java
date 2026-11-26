package ua.expensetracker.lab.jvm;

import java.util.ArrayList;
import java.util.List;

/** Opt-in JVM failure demonstrations. Run in a disposable JVM with a small heap. */
public final class JvmFailureDemo {
    private static final List<byte[]> RETAINED = new ArrayList<>();
    private static final List<LeakyOwner> RETAINED_OWNERS = new ArrayList<>();

    private JvmFailureDemo() { }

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

    private static void leakUntilOutOfMemory() {
        while (true) RETAINED.add(new byte[1024 * 1024]);
    }

    private static void allocateUntilOutOfMemory() {
        List<byte[]> temporary = new ArrayList<>();
        try {
            while (true) temporary.add(new byte[1024 * 1024]);
        } catch (OutOfMemoryError expected) {
            System.err.println("Expected OOM after retaining " + temporary.size() + " MiB");
        }
    }

    private void leakThroughInnerClass() {
        while (true) RETAINED_OWNERS.add(new LeakyOwner());
    }

    private static int overflowStack(int depth) {
        return 1 + overflowStack(depth + 1);
    }

    /** Non-static inner instances retain their enclosing demo instance. */
    private final class LeakyOwner {
        @SuppressWarnings("unused")
        private final byte[] payload = new byte[1024 * 1024];
    }
}
