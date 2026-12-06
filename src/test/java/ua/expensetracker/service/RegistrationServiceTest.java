package ua.expensetracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.Currency;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.util.PasswordHasher;

class RegistrationServiceTest {
    @Test
    void registrationCreatesThePrimaryWalletWithZeroBalance() {
        var users = new InMemoryRepository<ua.expensetracker.model.User>();
        var wallets = new InMemoryRepository<ua.expensetracker.model.Wallet>();
        var categories = new InMemoryRepository<Category>();
        var service = new RegistrationService(new UserService(users, new PasswordHasher()), wallets, categories);

        var user = service.register("zero_balance", "secure password", Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA"));

        assertThat(wallets.findByUserId(user.id())).singleElement().satisfies(wallet ->
                assertThat(wallet.balance().amount()).isEqualByComparingTo("0.00"));
    }

    @Test
    void rollsBackUserAndWalletWhenDefaultCategoryCannotBeSaved() {
        var users = new InMemoryRepository<ua.expensetracker.model.User>();
        var wallets = new InMemoryRepository<ua.expensetracker.model.Wallet>();
        var categories = new InMemoryRepository<Category>() {
            @Override public Category save(Category category) {
                throw new IllegalStateException("simulated storage failure");
            }
        };
        var service = new RegistrationService(new UserService(users, new PasswordHasher()), wallets, categories);

        assertThrows(IllegalStateException.class, () -> service.register("student_2", "secure password",
                Currency.getInstance("UAH"), Locale.forLanguageTag("uk-UA")));

        assertEquals(0, users.findAll().size());
        assertEquals(0, wallets.findAll().size());
    }
}
