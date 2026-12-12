package ua.expensetracker.lab.generics;

import java.util.ArrayList;
import java.util.List;

/** Демонструє, що параметри узагальненого типу списку не зберігаються в об’єкті під час виконання. */
public final class TypeErasureDemo {
    /** Забороняє створювати екземпляри класу зі статичними демонстраційними методами. */
    private TypeErasureDemo() { }

    /** Перевіряє, чи мають списки з різними параметрами однаковий клас під час виконання. */
    public static boolean sameRuntimeClass() {
        List<String> words = new ArrayList<>();
        List<Integer> numbers = new ArrayList<>();
        return words.getClass() == numbers.getClass();
    }

    /** Виводить результат демонстрації стирання узагальнених типів. */
    public static void main(String[] args) {
        System.out.println("List<String> and List<Integer> have same runtime class: " + sameRuntimeClass());
    }
}
