package ua.expensetracker.util;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Містить допоміжні операції для роботи з колекціями та узагальненими типами. */
public final class CollectionUtils {
    /** Забороняє створювати екземпляри класу зі статичними методами. */
    private CollectionUtils() { }

    /** Повертає множину робочих днів тижня з понеділка по п’ятницю. */
    public static EnumSet<DayOfWeek> weekdays() {
        return EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
    }

    /** Копіює значення з джерела до приймача, використовуючи правила узагальненого типу PECS. */
    public static <T> void copy(List<? extends T> source, List<? super T> destination) {
        destination.addAll(source);
    }

    /** Створює змінну копію переданого списку. */
    public static <T> List<T> copyOf(List<? extends T> source) {
        List<T> result = new ArrayList<>();
        copy(source, result);
        return result;
    }
}
