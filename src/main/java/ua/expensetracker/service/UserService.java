package ua.expensetracker.service;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.util.PasswordHasher;

public final class UserService {
    private final Repository<User> users;
    private final PasswordHasher passwordHasher;
    private final AtomicLong nextId;

    public UserService(Repository<User> users, PasswordHasher passwordHasher) {
        this.users = Objects.requireNonNull(users);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.nextId = new AtomicLong(users.findAll().stream().mapToLong(User::id).max().orElse(0) + 1);
    }

    public synchronized User register(String username, String password, Currency currency, Locale locale) {
        if (password == null || password.length() < 8) throw new IllegalArgumentException("Password must contain at least 8 characters");
        String normalized = Objects.requireNonNull(username).trim();
        if (users.findAll().stream().anyMatch(user -> user.username().equalsIgnoreCase(normalized))) {
            throw new IllegalArgumentException("Username is already taken");
        }
        long id = nextId.getAndIncrement();
        User user = new User(id, normalized, passwordHasher.hash(password), currency, locale);
        return users.save(user);
    }

    public Optional<User> authenticate(String username, String password) {
        if (username == null || password == null) return Optional.empty();
        return users.findAll().stream().filter(user -> user.username().equalsIgnoreCase(username.trim()))
                .filter(user -> passwordHasher.verify(password, user.passwordHash())).findFirst();
    }

    public boolean remove(long userId) {
        return users.deleteById(userId);
    }
}
