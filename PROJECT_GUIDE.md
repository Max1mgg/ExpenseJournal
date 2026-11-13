# Посібник проєктом «Журнал витрат»

Цей файл пояснює поточну версію коду простою мовою. Класи згруповані за пакетами. Для кожного класу вказано роль і його доступні операції; конструктори згадані окремо. Тестові класи перевіряють поведінку відповідних класів і не є частиною застосунку.

## На якому ми етапі

Зараз завершені етапи 1–3 із чотирьохетапного плану. Ми ще не завершили весь піврічний план: етап 4 попереду. Він охоплює ручний DI-контекст і граф залежностей, аудит SOLID, експерименти з JVM/GC та SonarQube. У SDD ці вимоги залишаються запланованими, їх не слід вважати вже реалізованими.

На поточному етапі є вебсценарій реєстрації, входу та додавання витрати, збереження у пам'яті або PostgreSQL, доменна логіка, навчальні структури даних та звіти. Для реального збереження після перезапуску потрібен PostgreSQL. Якщо `EXPENSE_DB_URL` не задано, застосунок працює зі сховищем у пам'яті.

## Як працює застосунок

`Main` читає змінні середовища та запускає `WebServer`. Сервер передає HTTP-запити через `DispatcherServlet` до контролерів. `AuthFilter` захищає сторінки після входу. Контролери викликають сервіси, а сервіси працюють із контрактом `Repository`; конкретною реалізацією може бути сховище у пам'яті або JDBC. Модельні класи зберігають правила для витрат, грошей, категорій, гаманців і користувачів.

## Точка входу й конфігурація

### `Main`

Точка входу програми. `main(args)` читає `PORT`; коли `EXPENSE_DB_URL` не заданий, запускає in-memory сервер. Якщо URL заданий, читає налаштування БД, створює схему і запускає сервер з JDBC-репозиторіями. `banner()` формує рядок з назвою, версією і версією Java. `version()` бере версію з JAR-маніфесту або повертає `dev` під час запуску з IDE.

### `DatabaseConfig`

Зберігає URL і облікові дані PostgreSQL. Конструктор приймає їх; `fromEnvironment()` читає `EXPENSE_DB_URL`, `EXPENSE_DB_USER`, `EXPENSE_DB_PASSWORD`; `openConnection()` створює JDBC-з'єднання і може кинути `SQLException`; `openConnectionUnchecked()` надає варіант для фабрики, яка не декларує checked exception.

### `SchemaInitializer`

`initialize(database)` читає SQL-файл схеми та виконує його через з'єднання з базою, щоб таблиці існували до запуску JDBC-репозиторіїв.

## Доменна модель (`model`)

### `BaseEntity`

Базовий клас сутностей з ідентифікатором. Конструктор задає `id`; `id()` повертає його; `setId(id)` встановлює його після створення запису, наприклад після INSERT із generated ID.

### `Money`

Record з `BigDecimal amount` і `Currency currency`, щоб сума не втрачала точність і завжди мала валюту. Конструктор перевіряє допустимі значення. `add(other)` та `subtract(other)` рахують суму/різницю тільки для сумісної валюти й повертають новий `Money`.

### `Expense`

Описує витрату: власник, гаманець, гроші, дата, категорія, підкатегорія, опис, контрагент, локація, теги й статус. `builder()` створює Builder. Гетери на кшталт `money()`, `date()`, `category()`, `tags()` повертають відповідні дані. `cancel()` змінює статус витрати. Внутрішній `Builder` має методи `id`, `userId`, `walletId`, `money`, `date`, `category`, `subcategoryId`, `subcategory`, `description`, `counterparty`, `location`, `tags`, `addTag`, `status`: кожен задає поле та повертає Builder для ланцюжка викликів. `build()` перевіряє дані й створює `Expense`.

### `ExpenseStatus`

Enum можливих станів витрати. Він не має власних методів; значення використовуються моделлю, фільтрами та аналітикою.

### `Category`

Категорія належить користувачу й може мати батьківську категорію через `parentId`. Конструктор створює категорію; `userId()`, `parentId()`, `name()` читають поля; `setName()` змінює назву з перевіркою; `equals()` і `hashCode()` визначають порівняння категорій; `toString()` дає текстове представлення.

### `Tag`

Мітка витрати. Конструктор перевіряє і задає ID, власника та назву; `userId()` і `name()` повертають ці значення.

### `Wallet`

Гаманець має власника, назву, валюту та баланс. Конструктор задає початковий стан; `userId()`, `name()`, `currency()`, `balance()` читають його; `deposit(money)` збільшує баланс; `withdraw(money)` зменшує баланс після перевірки валюти й достатності коштів.

### `User`

Обліковий запис із username, хешем пароля, основною валютою та локаллю. Конструктор перевіряє username (3–30 латинських літер/цифр/`_`) і непорожні залежні значення. `username()`, `passwordHash()`, `baseCurrency()`, `locale()` повертають поля. Пароль у відкритому вигляді в об'єкті не зберігається.

## Репозиторії (`repository`)

### `Repository<T>`

Спільний контракт збереження: `save(entity)` створює або оновлює запис; `findById(id)` шукає один запис; `findAll()` повертає всі; `deleteById(id)` видаляє за ідентифікатором і повідомляє, чи знайшовся запис.

### `InMemoryRepository<T>`

Зберігає об'єкти в `HashMap` і реалізує `Repository`. `save`, `findById`, `findAll`, `deleteById` виконують операції з картою; корисний для локального запуску та тестів без PostgreSQL.

### JDBC-репозиторії

`JdbcUserRepository`, `JdbcWalletRepository`, `JdbcCategoryRepository` та `JdbcExpenseRepository` реалізують той самий контракт для своїх типів. Конструктор отримує постачальника `Connection`. У кожному `save()` виконується параметризований SQL і мапиться результат; `findById()` читає один запис; `findAll()` читає набір; `deleteById()` видаляє його. Внутрішні mapper-и перетворюють `ResultSet` у модель; усі вхідні значення передаються через `PreparedStatement`.

`JdbcTransferRepository.transfer(userId, fromWalletId, toWalletId, amount, note)` блокує гаманці у сталому порядку, змінює два баланси та додає рядок переказу в одній транзакції. Якщо операція не вдається, транзакція відкочується.

`JdbcRepositoryException` — unchecked-обгортка для помилок JDBC: конструктор зберігає повідомлення та початкову причину.

## Сервіси (`service`)

### `UserService`

Працює з обліковими записами. Конструктор приймає репозиторій і `PasswordHasher`. `register(username, password, currency, locale)` перевіряє пароль і унікальність username, хешує пароль та зберігає користувача. `authenticate(username, password)` шукає обліковий запис і перевіряє пароль, повертає `Optional`.

### `ExpenseService`

Керує впливом витрат на сховище та баланс. `add(expense)` зберігає витрату і коригує відповідний гаманець; `remove(expenseId)` видаляє витрату та повертає результат. Конструктор отримує репозиторії витрат і гаманців.

### `ExpenseAnalytics`

`sumByCategory(expenses)` Stream API-ом підсумовує підтверджені витрати за категорією та валютою. Вкладений `CategoryTotal` містить ID/назву категорії, валюту й суму результату.

### `WalletTransferService`

`transfer(from, to, amount)` виконує переказ між двома об'єктами Wallet, блокуючи їх за порядком ID, щоб уникати циклічного очікування блокувань.

## Алгоритми й структури (`algorithm`, `structure`)

### `ExpenseAlgorithms`

`mergeSortByDate(expenses)` повертає новий список, відсортований Merge Sort за датою; `sortByAmount(expenses)` сортує для подальшого пошуку за сумою; `binarySearchAmount(sorted, amount)` шукає суму у вже відсортованому списку й повертає позицію або від'ємний результат, коли збігу немає.

### `CustomLinkedList<E>`

Власний двобічний список з обмеженою місткістю. Конструктори задають типову або явну місткість; `capacity()` і `size()` повертають її та поточний розмір. `add()` додає елемент за правилами обмеженого журналу; `addFirst()`/`addLast()` додають на краї; `add(index, value)` вставляє за позицією; `get(index)` читає; `remove(index)`, `remove(value)`, `removeFirst()`, `removeLast()` видаляють; `first()`/`last()` читають краї; `clear()` очищає; `iterator()` дає обхід. Методи `hasNext()`, `next()`, `remove()` реалізують ітератор.

### `CustomHashMap<K,V>`

Навчальна хеш-мапа з ланцюжками колізій і розширенням таблиці. Конструктори задають розмір; `put()` додає/замінює та повертає попереднє значення; `get()` читає; `containsKey()` перевіряє ключ; `remove()` видаляє й повертає значення; `size()`, `isEmpty()`, `clear()` описують/очищають стан.

### `LRUCache<K,V>`

Кеш з обмеженою місткістю: найдавніше використаний запис видаляється першим. Конструктори задають розмір; `get()` читає і робить запис найновішим; `containsKey()` перевіряє наявність; `put()` додає/оновлює; `remove()` видаляє; `size()`, `capacity()`, `clear()` керують станом.

### `ExpenseBst`

Дерево пошуку витрат за сумою. `add(expense)` вставляє вузол у правильну гілку; `size()` повертає кількість; `inOrder()` рекурсивно обходить «ліво-вузол-право» і дає витрати за зростанням суми.

## Фільтри, команди й звіти

### Strategy-фільтри

`ExpenseFilterStrategy` задає метод `filter(expenses)`. `DateFilterStrategy(from,to)` залишає витрати в межах дат; `AmountFilterStrategy(min,max)` — у межах сум; `CategoryFilterStrategy(categoryId)` — вибраної категорії. Їхній `filter()` повертає новий список і дає перемикати умови без великого switch.

### Command

`Command` задає `execute()` та `undo()`. `AddExpenseCommand` отримує сервіс і витрату: `execute()` додає її, `undo()` скасовує додавання. `CommandHistory.execute(command)` виконує команду й записує у власну обмежену історію; `undoLast()` скасовує останню, якщо вона є; `size()` повертає кількість записаних команд.

### Decorator звітів

`Report` задає `expenses()` і `render()`. `BasicReport(expenses)` зберігає незмінну копію списку; `expenses()` повертає її, `render()` дає коротке базове представлення. `ReportDecorator(report)` обгортає інший звіт і за замовчуванням передає виклик `expenses()` далі.

`CurrencyConverterDecorator(report, from, to, rates)` створює представлення сум у потрібній валюті; `expenses()` повертає конвертовані дані, `render()` зберігає формат базового звіту. `CsvFormatDecorator.render()` формує CSV; `HtmlFormatDecorator.render()` формує HTML. Декоратори можна комбінувати.

### PDF

`PdfReportGenerator.generate(lines)` будує PDF-байти з рядків. `PdfReportService` отримує `ExecutorService` і генератор; `generate(lines)` відправляє роботу у фон і повертає `Future<byte[]>`; `close()` зупиняє пул потоків.

## Веб (`web`)

### `WebServer`

Створює вбудований Tomcat. `start(port)` запускає сервер зі сховищами у пам'яті; перевантажений `start(port, repositories...)` приймає репозиторії, створює сервіси, маршрути, сервлет і фільтр та запускає Tomcat.

### `DispatcherServlet` і `WebController`

`WebController.handle(request,response)` — спільний контракт контролера. `DispatcherServlet` зберігає окремі GET/POST карти маршрутів; конструктор їх копіює; `doGet()` і `doPost()` викликають маршрутизацію для свого HTTP-методу. Невідомий шлях повертає 404.

### Контролери

`RegistrationController.handle()` показує форму на GET, на POST створює користувача, гаманець і початкову категорію та перенаправляє на вхід. При помилці повторно показує форму з поясненням. `renderForm()` генерує HTML; `escapeHtml()` екранує повідомлення; `translateError()` перекладає відомі помилки валідації.

`LoginController.handle()` на GET показує форму; на POST перевіряє пароль, створює сесію і перенаправляє на dashboard або повертає помилку. `LogoutController.handle()` завершує сесію і перенаправляє користувача на вхід.

`ExpenseController.handle()` показує dashboard користувача та обробляє POST з новою витратою через `ExpenseService`. `ReportController.handle()` показує сторінку звітів.

### `AuthFilter`

`doFilter(request,response,chain)` перевіряє наявність user ID у `HttpSession`. Без сесії перенаправляє на login; із сесією передає запит наступному елементу ланцюжка.

## I/O та утиліти

`BackupService.writeExpenses(path, expenses)` записує список витрат у CSV через NIO. `ConfigLoader.load(path)` читає Java Properties із файлу.

`LocaleFormat(locale)` зберігає локаль користувача; `formatDate(date)` форматує дату локалізовано; `formatMoney(amount,currency)` локалізує суму й валюту.

`ExpenseGrouping.groupByMonth(expenses)` групує витрати за `YearMonth`. `CollectionUtils.weekdays()` повертає EnumSet робочих днів; `copy(source,destination)` копіює список з PECS-типами; `copyOf(source)` повертає копію.

`PasswordHasher.hash(password)` створює salted-хеш; `verify(password,encoded)` перевіряє кандидат проти закодованого хешу.

## Навчальні лабораторні класи (`lab`)

`StageOneBenchmark.main()` запускає порівняння структур, пошуку та сортування. `HashCollisionDemo.main()` показує деградацію власної мапи при поганому hashCode; внутрішні `equals()` та `hashCode()` задають однакову хеш-значність для демонстраційних ключів.

`TypeErasureDemo.sameRuntimeClass()` перевіряє стирання параметрів generics під час виконання; `main()` показує результат.

`RaceConditionDemo.incrementWithBarrier(ready,release)` синхронізує потоки так, щоб показати втрату оновлення; `value()` читає баланс. `SynchronizedBalance.add()` і `value()` синхронізують зміну й читання. `AtomicBalance.add()` та `value()` працюють з `AtomicInteger`. `VolatileFlagDemo.signalReady()` встановлює volatile-прапорець, `isReady()` читає його.

`DeadlockDemo.demonstratesDeadlock()` запускає демонстраційні потоки з протилежним порядком блокувань і повертає результат перевірки; це лише ізольована лабораторна демонстрація.

## Ресурси та тести

`src/main/resources/db/schema.sql` задає таблиці PostgreSQL; `logback.xml` налаштовує логування. `src/test/java` містить JUnit-тести для моделей, алгоритмів, сервісів, репозиторіїв, вебсценаріїв, звітів, NIO та навчальних структур. Тести допомагають зафіксувати очікувану поведінку, але не є кодом запуску застосунку.

Щоб відкрити вебзастосунок локально, запускай `Main` в IntelliJ або виконай `mvn clean package` і `java -jar target/expense-journal.jar`; потім відкрий `http://localhost:8080/register`.
