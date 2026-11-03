package ua.expensetracker.lab.generics;

import java.util.ArrayList;
import java.util.List;

/** Small classroom example: generic type arguments are not kept in a List object at runtime. */
public final class TypeErasureDemo {
    private TypeErasureDemo() { }

    public static boolean sameRuntimeClass() {
        List<String> words = new ArrayList<>();
        List<Integer> numbers = new ArrayList<>();
        return words.getClass() == numbers.getClass();
    }

    public static void main(String[] args) {
        System.out.println("List<String> and List<Integer> have same runtime class: " + sameRuntimeClass());
    }
}
