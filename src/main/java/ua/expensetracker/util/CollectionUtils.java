package ua.expensetracker.util;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public final class CollectionUtils {
    private CollectionUtils() { }

    public static EnumSet<DayOfWeek> weekdays() {
        return EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    }

    /** Copies values from the producer into the consumer (PECS: producer extends, consumer super). */
    public static <T> void copy(List<? extends T> source, List<? super T> destination) {
        destination.addAll(source);
    }

    public static <T> List<T> copyOf(List<? extends T> source) {
        List<T> result = new ArrayList<>();
        copy(source, result);
        return result;
    }
}
