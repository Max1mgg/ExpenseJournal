package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Currency;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.User;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.util.PasswordHasher;

class UserServiceTest {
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
