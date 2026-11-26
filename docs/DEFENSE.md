# Матеріали до захисту

## Демонстраційний сценарій

1. Запустити `mvn clean verify`, потім `java -jar target/expense-journal.jar`.
2. Відкрити `http://localhost:8080/register`, створити користувача та увійти.
3. Додати витрату через dashboard, перевірити список і сформувати звіт.
4. Пояснити розділення web → service → repository, підміну реалізації сховища та ручний `ApplicationContext`.
5. Показати Builder у `Expense`, Strategy у фільтрах і Decorator у форматуванні звітів.
6. Запустити `mvn clean verify` і показати результати тестів. Для JDBC-демо потрібен окремо налаштований PostgreSQL.

Поточна локальна перевірка: production і test sources компілюються на Java 21 із `-Xlint:all`; JUnit: 61/61 успішно. OOM зібрано на Serial GC та G1, `inner`-режим створив heap dump, `stack` відтворив `StackOverflowError`. Це запуск через наявні локальні JUnit/Maven-артефакти, а не `mvn clean verify`.

## Архітектурні тези

- Сервіси залежать від інтерфейсу `Repository`, а не від конкретного JDBC чи in-memory класу.
- Звіт рахує підтверджені витрати за категорією окремо для кожної валюти.
- `ApplicationContext` створює репозиторії, сервіси й контролери вручну без DI-фреймворку.
- `DependencyGraph` задає порядок ініціалізації та явно відхиляє цикли й відсутні залежності.
- Небезпечні JVM та concurrency експерименти містяться в `lab` і запускаються окремо від вебзастосунку.
- Аудит наявної історії Git: останні коміти мають змістовні Conventional Commit повідомлення; фінальний коміт робити лише після закриття зовнішніх перевірок.

## JVM / GC лабораторна робота

Запускати лише в окремому процесі з обмеженою пам'яттю:

```powershell
java -Xms16m -Xmx32m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=target -Xlog:gc*:file=target/gc.log -cp target/classes ua.expensetracker.lab.jvm.JvmFailureDemo leak
java -Xms16m -Xmx32m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=target -Xlog:gc*:file=target/gc.log -cp target/classes ua.expensetracker.lab.jvm.JvmFailureDemo inner
java -Xms16m -Xmx32m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=target -Xlog:gc*:file=target/gc.log -cp target/classes ua.expensetracker.lab.jvm.JvmFailureDemo oom
java -Xss256k -cp target/classes ua.expensetracker.lab.jvm.JvmFailureDemo stack
```

Режими `leak` та `inner` навмисно утримують пам'ять статичними колекціями; `inner` додатково демонструє, як нестатичний внутрішній клас утримує зовнішній об'єкт. Режим `oom` ловить очікуване `OutOfMemoryError`. Для порівняння GC повторити запуск із `-XX:+UseSerialGC` та `-XX:+UseG1GC`. Heap dump і логи — локальні артефакти діагностики, їх не комітити.

## SonarQube

Потрібні запущений SonarQube сервер та токен із правом аналізу. Після `mvn clean verify`:

```powershell
$env:SONAR_TOKEN = "<token>"
mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar `
  -Dsonar.projectKey=expense-journal `
  -Dsonar.host.url=http://localhost:9000 `
  -Dsonar.token=$env:SONAR_TOKEN
```

Зберегти URL або скриншот Quality Gate і перелік виправлених/обґрунтовано прийнятих smell у звіт захисту. Не записувати токен у Git.
