package ua.expensetracker.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import ua.expensetracker.exception.ValidationException;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

/** Виконує операції з витратами та узгоджує підтверджені зміни з балансом гаманця. */
public final class ExpenseService {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final Repository<Expense> expenses;
    private final Repository<Category> categories;
    private final WalletService walletService;
    private final AtomicLong nextId;
    private final Clock clock;

    /** Створює сервіс із сховищами витрат і гаманців без сховища категорій. */
    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets) { this(expenses, wallets, null); }

    /** Створює сервіс зі сховищами витрат, гаманців і категорій. */
    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets, Repository<Category> categories) {
        this(expenses, wallets, categories, Clock.systemDefaultZone());
    }

    /** Створює сервіс із заданими сховищами та джерелом системного часу. */
    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets,
                          Repository<Category> categories, Clock clock) {
        this(expenses, categories, new WalletService(wallets), clock);
    }

    /** Ініціалізує залежності та визначає наступний доступний ідентифікатор витрати. */
    public ExpenseService(Repository<Expense> expenses, Repository<Category> categories,
                          WalletService walletService, Clock clock) {
        this.expenses = Objects.requireNonNull(expenses);
        this.categories = categories;
        this.walletService = Objects.requireNonNull(walletService);
        this.clock = Objects.requireNonNull(clock);
        this.nextId = new AtomicLong(expenses.findAll().stream().mapToLong(Expense::id).max().orElse(0) + 1);
    }

    /** Повертає сервіс, що керує балансами гаманців. */
    public WalletService walletService() { return walletService; }

    /** Повертає всі витрати вказаного користувача. */
    public List<Expense> findForUser(long userId) { return expenses.findByUserId(userId); }

    /** Повертає код валюти основного гаманця або гривню за замовчуванням. */
    public String currencyForUser(long userId) {
        return walletService.findPrimary(userId).map(w -> w.currency().getCurrencyCode()).orElse("UAH");
    }

    /** Повертає категорії користувача або повідомляє про відсутнє сховище. */
    public List<Category> categoriesForUser(long userId) {
        if (categories == null) throw new IllegalStateException("Category repository is not configured");
        return categories.findByUserId(userId);
    }

    /** Перевіряє дані та створює підтверджену витрату в основному гаманці користувача. */
    public Expense addForUser(long userId, BigDecimal amount, LocalDate date, long categoryId, String description) {
        requireAmount(amount);
        requireNotFuture(date);
        requireDescription(description);
        Category category = ownedCategory(userId, categoryId);
        Wallet wallet = walletService.primaryWallet(userId);
        return add(Expense.builder().id(nextId.getAndIncrement()).userId(userId).walletId(wallet.id())
                .money(new Money(amount, wallet.currency())).date(date).category(category)
                .description(description).build());
    }

    /** Зберігає витрату та списує її суму з балансу, відновлюючи баланс при помилці сховища. */
    public Expense add(Expense expense) {
        Objects.requireNonNull(expense, "expense");
        requireNotFuture(expense.date());
        requireAmount(expense.money().amount());
        Wallet wallet = walletService.require(expense.walletId());
        if (wallet.userId() != expense.userId()) throw new ValidationException("Гаманець належить іншому користувачу");
        if (!wallet.currency().equals(expense.money().currency()))
            throw new ValidationException("Валюта витрати не відповідає валюті гаманця");
        boolean charge = affectsBalance(expense);
        if (charge) walletService.withdraw(wallet.id(), expense.money());
        try {
            return expenses.save(expense);
        } catch (RuntimeException failure) {
            if (charge) walletService.refund(wallet.id(), expense.money());
            throw failure;
        }
    }

    /** Видаляє витрату за ідентифікатором і повертає, чи було її знайдено. */
    public boolean remove(long expenseId) {
        return expenses.findById(expenseId).map(this::delete).orElse(false);
    }

    /** Видаляє витрату лише тоді, коли вона належить заданому користувачу. */
    public boolean removeForUser(long userId, long expenseId) {
        return expenses.findById(expenseId).filter(e -> e.userId() == userId).map(this::delete).orElse(false);
    }

    /** Видаляє унікальні витрати користувача та повертає кількість видалених записів. */
    public int removeManyForUser(long userId, Collection<Long> expenseIds) {
        if (expenseIds == null || expenseIds.isEmpty()) throw new ValidationException("Оберіть хоча б одну витрату");
        int removed = 0;
        for (Long id : new LinkedHashSet<>(expenseIds)) if (id != null && removeForUser(userId, id)) removed++;
        return removed;
    }

    /** Створює копію витрати користувача з поточною датою та підтвердженим статусом. */
    public Expense repeatForUser(long userId, long expenseId) {
        Expense source = requireOwnedExpense(userId, expenseId);
        return add(copy(source, nextId.getAndIncrement(), source.money(), LocalDate.now(clock),
                source.category(), source.description(), ExpenseStatus.CONFIRMED));
    }

    /** Оновлює витрату користувача та узгоджує різницю суми з балансом гаманця. */
    public Expense updateForUser(long userId, long expenseId, BigDecimal amount, LocalDate date,
                                 long categoryId, String description) {
        requireAmount(amount);
        requireNotFuture(date);
        requireDescription(description);
        Expense source = requireOwnedExpense(userId, expenseId);
        Category category = ownedCategory(userId, categoryId);
        Wallet wallet = walletService.require(source.walletId());
        if (wallet.userId() != userId) throw new ValidationException("Гаманець не знайдено");
        Expense updated = copy(source, expenseId, new Money(amount, wallet.currency()), date, category,
                description, source.status());
        boolean charged = affectsBalance(source);
        if (charged) walletService.adjust(wallet.id(), source.money(), updated.money());
        try {
            return expenses.save(updated);
        } catch (RuntimeException failure) {
            if (charged) walletService.adjust(wallet.id(), updated.money(), source.money());
            throw failure;
        }
    }

    /** Видаляє витрату зі сховища та повертає списані для неї кошти. */
    private boolean delete(Expense expense) {
        if (!expenses.deleteById(expense.id())) return false;
        if (affectsBalance(expense)) walletService.refund(expense.walletId(), expense.money());
        return true;
    }

    /** Показує, чи впливає статус витрати на баланс гаманця. */
    private static boolean affectsBalance(Expense expense) { return expense.status() == ExpenseStatus.CONFIRMED; }

    /** Повертає категорію лише тоді, коли вона належить заданому користувачу. */
    private Category ownedCategory(long userId, long categoryId) {
        if (categories == null) throw new IllegalStateException("Category repository is not configured");
        return categories.findById(categoryId).filter(c -> c.userId() == userId)
                .orElseThrow(() -> new ValidationException("Оберіть одну зі своїх категорій"));
    }

    /** Повертає витрату лише тоді, коли вона належить заданому користувачу. */
    private Expense requireOwnedExpense(long userId, long expenseId) {
        return expenses.findById(expenseId).filter(e -> e.userId() == userId)
                .orElseThrow(() -> new ValidationException("Витрату не знайдено"));
    }

    /** Перевіряє, що сума додатна, має до двох знаків і не перевищує ліміт. */
    private static void requireAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new ValidationException("Сума має бути більшою за нуль");
        if (amount.compareTo(MAX_AMOUNT) > 0) throw new ValidationException("Сума не може перевищувати 1 000 000 000");
        if (amount.stripTrailingZeros().scale() > 2) throw new ValidationException("Сума може мати не більше двох знаків після коми");
    }

    /** Перевіряє, що опис не перевищує допустиму довжину. */
    private static void requireDescription(String description) {
        if (description != null && description.trim().length() > 255)
            throw new ValidationException("Опис не може бути довшим за 255 символів");
    }

    /** Перевіряє наявність дати та забороняє витрати з майбутньою датою. */
    private void requireNotFuture(LocalDate date) {
        Objects.requireNonNull(date, "date");
        if (date.isAfter(LocalDate.now(clock))) throw new ValidationException("Дата не може бути в майбутньому");
    }

    /** Копіює дані витрати з переданими значеннями, зберігаючи її додаткові поля. */
    private static Expense copy(Expense source, Long id, Money money, LocalDate date, Category category,
                                String description, ExpenseStatus status) {
        Expense.Builder builder = Expense.builder().id(id).userId(source.userId()).walletId(source.walletId())
                .money(money).date(date).category(category).description(description).status(status)
                .tags(source.tags()).counterparty(source.counterparty()).location(source.location());
        if (source.subcategoryId() != null) builder.subcategoryId(source.subcategoryId());
        return builder.build();
    }
}
