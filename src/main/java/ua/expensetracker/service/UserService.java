package ua.expensetracker.service;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.util.PasswordHasher;

/** Керує реєстрацією, автентифікацією та видаленням користувачів. */
public final class UserService {
    private final Repository<User> users;
    private final PasswordHasher passwordHasher;
    private final AtomicLong nextId;
    private final String dummyHash;
    private final Clock clock;
    private final Map<String, Deque<Instant>> failedLogins = new ConcurrentHashMap<>();

    /** Створює сервіс користувачів із системним джерелом часу. */
    public UserService(Repository<User> users, PasswordHasher passwordHasher) {
        this(users, passwordHasher, Clock.systemUTC());
    }

    /** Ініціалізує сховище, хешувач, годинник і лічильник нових ідентифікаторів. */
    public UserService(Repository<User> users, PasswordHasher passwordHasher, Clock clock) {
        this.users = Objects.requireNonNull(users);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.clock = Objects.requireNonNull(clock);
        this.dummyHash = passwordHasher.hash("dummy-authentication-password");
        this.nextId = new AtomicLong(users.findAll().stream().mapToLong(User::id).max().orElse(0) + 1);
    }

    /** Перевіряє унікальність імені та зберігає нового користувача з хешем пароля. */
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

    /** Автентифікує користувача з IP-адресою за замовчуванням для обмеження спроб. */
    public Optional<User> authenticate(String username, String password) {
        return authenticate(username, password, "unknown");
    }

    /** Перевіряє облікові дані та обмежує частоту невдалих спроб входу. */
    public Optional<User> authenticate(String username, String password, String ip) {
        Instant now = clock.instant();
        purgeExpiredAttempts(now);
        if (username == null || password == null) return Optional.empty();
        String key = username.trim().toLowerCase(Locale.ROOT) + "|" + Objects.toString(ip, "unknown");
        Deque<Instant> attempts = failedLogins.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (attempts) {
            if (attempts.size() >= 5) throw new TooManyLoginAttemptsException();
        }
        User user = users.findAll().stream().filter(item -> item.username().equalsIgnoreCase(username.trim())).findFirst().orElse(null);
        boolean valid = passwordHasher.verify(password, user == null ? dummyHash : user.passwordHash());
        if (valid && user != null) { failedLogins.remove(key); return Optional.of(user); }
        synchronized (attempts) { attempts.addLast(now); }
        return Optional.empty();
    }

    /** Видаляє спроби входу, старші за період зберігання. */
    private void purgeExpiredAttempts(Instant now) {
        Instant cutoff = now.minus(Duration.ofMinutes(15));
        failedLogins.forEach((key, attempts) -> {
            synchronized (attempts) {
                while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) attempts.removeFirst();
                if (attempts.isEmpty()) failedLogins.remove(key, attempts);
            }
        });
    }

    /** Видаляє користувача зі сховища за його ідентифікатором. */
    public boolean remove(long userId) {
        return users.deleteById(userId);
    }
}
