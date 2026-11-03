# Журнал витрат (Expense Journal)

Навчальний пет-проєкт: облік особистих витрат на Java 21 (Maven, PostgreSQL, сервлети).
Повний опис вимог, діаграм та архітектури: [SDD.md](SDD.md).

## Вимоги до середовища

| Інструмент | Версія |
|---|---|
| JDK | 21 або новіша |
| Maven | 3.8.6 або новіша (або вбудований у IntelliJ IDEA) |
| PostgreSQL | потрібен з Етапу 3.2 |

## Збірка та запуск

```bash
# повна збірка: очищення, компіляція, тести, упаковка в fat-jar
mvn clean package

# запуск виконуваного JAR
java -jar target/expense-journal.jar
```

Очікуваний результат запуску: рядок у консолі виду `Запуск: Журнал витрат v1.0-SNAPSHOT (Java 21)`.

## Корисні команди

| Команда | Що робить |
|---|---|
| `mvn clean` | Видаляє каталог `target/` |
| `mvn compile` | Компілює код із `src/main` |
| `mvn test` | Компілює й запускає тести |
| `mvn package` | Збирає JAR (разом із фазами `compile` і `test`) |
| `mvn dependency:tree` | Показує дерево залежностей і їхні scope |
| `mvn versions:display-dependency-updates` | Показує, які залежності мають новіші версії |

## Демонстрації етапу 1.3

Структури даних і навчальні вимірювання можна запускати з IntelliJ IDEA як звичайні класи:

- `ua.expensetracker.lab.benchmark.StageOneBenchmark` — порівняння видалення з початку `CustomLinkedList` і `ArrayList`, лінійний пошук та insertion sort.
- `ua.expensetracker.lab.collision.HashCollisionDemo` — вплив константного `hashCode()` на ланцюжок колізій у власній хеш-мапі.

Бенчмарки виконують два прогрівальні раунди й виводять медіану п'яти замірів для поточного запуску JVM; це навчальне порівняння, не заміна JMH. Квадратичне сортування обмежене 10 000 елементами; повний список розмірів до 100 000 використовується для лінійного пошуку.

`CustomLinkedList` за замовчуванням зберігає до 20 останніх елементів, а `LRUCache` — до 5 записів. Обидва типи мають конструктори з явною місткістю для інших сценаріїв.

## Етап 2

Основна логіка розміщена у простих пакетах `model`, `repository`, `service`, `algorithm`, `structure`, `report`, `filter` і `command`. Для навчальних прикладів відкрий `TypeErasureDemo`; для сортування й пошуку використовуй `ExpenseAlgorithms`. Деталі обмежень і зв'язків між вимогами дивись у розділах TR-08…TR-16 файлу `SDD.md`.

## Життєвий цикл Maven у цьому проєкті

| Фаза | Що виконується |
|---|---|
| `validate` | `maven-enforcer-plugin`: перевірка версій Maven та JDK |
| `process-resources` | Копіювання `src/main/resources` (`logback.xml`, пізніше `schema.sql`) |
| `compile` | `maven-compiler-plugin`: компіляція Java 21 із `-Xlint:all` |
| `test-compile` | Компіляція тестів |
| `test` | `maven-surefire-plugin`: запуск тестів JUnit 5 |
| `package` | `maven-jar-plugin` збирає звичайний JAR, потім `maven-shade-plugin` перетворює його на fat-jar |
| `verify`, `install`, `deploy` | Не використовуються (`install` копіює JAR у локальний репозиторій `~/.m2`) |

## Scope залежностей

| Залежність | Scope | Чому |
|---|---|---|
| `slf4j-api` | `compile` | На API логування посилаємося в коді |
| `logback-classic` | `runtime` | Реалізація логування, потрібна лише під час запуску |
| `postgresql` | `runtime` | У коді працюємо через `java.sql.*`, драйвер підхоплюється автоматично |
| `junit-jupiter`, `assertj-core` | `test` | Лише для тестів, у fat-jar не потрапляють |

## Структура проєкту

```text
ExpenseJournal/
├── pom.xml
├── README.md
├── SDD.md
└── src/
    ├── main/
    │   ├── java/ua/expensetracker/Main.java
    │   └── resources/logback.xml
    └── test/java/ua/expensetracker/
```

Файли, які створює застосунок під час роботи (резервні копії, експорти, PDF-звіти), зберігаються в каталозі `data/` і не потрапляють у Git.
