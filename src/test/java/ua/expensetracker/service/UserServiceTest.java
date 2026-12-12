package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Currency;
import java.util.Locale;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.util.PasswordHasher;

/** Перевіряє автентифікацію, обмеження спроб входу та видалення застарілих лічильників. */
class UserServiceTest {
    /** Перевіряє автоматичне очищення застарілих записів невдалого входу. */
    @Test
    void removesExpiredLoginAttemptRecordsOnOtherAuthenticateCalls() throws Exception {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-06T10:00:00Z"));
        Clock clock = new Clock() {
            /** Повертає фіксований часовий пояс UTC. */
            @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
            /** Зберігає той самий тестовий годинник для будь-якого часового поясу. */
            @Override public Clock withZone(ZoneId zone) { return this; }
            /** Повертає змінюваний поточний момент тестового годинника. */
            @Override public Instant instant() { return now.get(); }
        };
        UserService service = new UserService(new InMemoryRepository<>(), new PasswordHasher(), clock);
        for (int attempt = 0; attempt < 5; attempt++) service.authenticate("stale-user", "wrong-password", "192.0.2.5");
        now.set(now.get().plusSeconds(16 * 60L));

        service.authenticate("other-user", "wrong-password", "192.0.2.5");

        var field = UserService.class.getDeclaredField("failedLogins");
        field.setAccessible(true);
        assertThat(((Map<?, ?>) field.get(service))).hasSize(1);
    }

    /** Перевіряє обмеження п’яти невдалих входів на пару імені та IP-адреси. */
    @Test
    void limitsFiveFailedAttemptsPerUsernameAndIpForFifteenMinutes() {
        UserService service = new UserService(new InMemoryRepository<>(), new PasswordHasher());
        for (int i = 0; i < 5; i++) assertThat(service.authenticate("nobody", "wrong-password", "192.0.2.1")).isEmpty();
        assertThatThrownBy(() -> service.authenticate("nobody", "wrong-password", "192.0.2.1"))
                .isInstanceOf(TooManyLoginAttemptsException.class);
        assertThat(service.authenticate("nobody", "wrong-password", "192.0.2.2")).isEmpty();
    }

    /** Перевіряє нечутливу до регістру автентифікацію та унікальність імені. */
    @Test
    void registersAndAuthenticatesCaseInsensitively() {
        InMemoryRepository<User> users = new InMemoryRepository<>();
        UserService service = new UserService(users, new PasswordHasher());
        service.register("student_1", "a secure password", Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA"));

        assertThat(service.authenticate("STUDENT_1", "a secure password")).isPresent();
        assertThat(service.authenticate("student_1", "wrong password")).isEmpty();
        assertThat(users.findAll().getFirst().passwordHash()).doesNotContain("a secure password");
        assertThatThrownBy(() -> service.register("STUDENT_1", "another secure password",
                Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
