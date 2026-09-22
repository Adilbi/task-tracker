# Task Tracker

Консольный трекер задач: обычные задачи, эпики с подзадачами, история просмотров.
Три взаимозаменяемых хранилища за одним интерфейсом `TaskManager`: в памяти, CSV-файл
и PostgreSQL — выбираются без изменения кода приложения.

## Стек

Java 17+, Maven, JUnit 5, JDBC (`org.postgresql:postgresql`).

## Навыки, которые прокачал на этом проекте

- **Java Core / ООП** — наследование (`Task` → `Epic`/`Subtask`), полиморфизм, работа с коллекциями (`HashMap`, `ArrayList`), свои `equals`/`hashCode`, enum'ы, кастомные unchecked-исключения
- **Структуры данных** — сам написал историю просмотров на двусвязном списке + хэш-карте (без `java.util.LinkedList`), чтобы добавление/удаление было за O(1)
- **Файлы** — `java.nio.file` (`Path`, `Files`), свой CSV-формат с экранированием кавычек, чтобы не ломался на запятых в тексте
- **JDBC** — впервые подключился к PostgreSQL напрямую через `java.sql` (без ORM), `PreparedStatement`, `ResultSet`, генерация id через `RETURN_GENERATED_KEYS`. Пул соединений пока не делал, коннект открывается на каждый запрос — знаю, что для продакшена нужен HikariCP, но для учебного проекта решил не усложнять
- **SQL** — написал DDL-схему с `FOREIGN KEY ... ON DELETE CASCADE`, `CHECK`-ограничениями
- **Maven** — настроил `pom.xml` с нуля (до этого был просто IntelliJ-модуль без сборщика), подключил зависимости, собрал runnable fat-jar через `shade-plugin`
- **JUnit 5** — писал тесты на менеджеры, разобрался с `@TempDir` для файловых тестов и `Assumptions.abort()`, чтобы тест на БД не валил сборку, если Postgres не поднят
- **Git/GitHub** — первый раз выкладывал проект через `gh` CLI прямо из терминала, а не руками через сайт

## Структура

```
src/main/java/tasktracker/            модель (Task, Epic, Subtask) и Main (CLI)
src/main/java/tasktracker/manager/    контракт TaskManager + In-memory/CSV реализации
src/main/java/tasktracker/manager/jdbc/  реализация поверх PostgreSQL
src/main/java/practice/               отдельное учебное упражнение (DI/тестирование), с трекером не связано
src/main/resources/schema.sql         DDL для PostgreSQL
src/test/java/...                     JUnit 5 тесты (зеркалят структуру main)
```

## Сборка и запуск

```bash
mvn test              # юнит-тесты (JdbcTaskManagerTest сам пропускается, если Postgres недоступен)
mvn package            # target/task-tracker.jar - runnable fat-jar со всеми зависимостями
java -jar target/task-tracker.jar
```

## Выбор хранилища

Хранилище выбирается переменной окружения `TASKTRACKER_STORAGE`
(или системным свойством `-Dtasktracker.storage=...`):

| Значение             | Реализация              | Где живут данные                     |
|----------------------|--------------------------|---------------------------------------|
| `file` (по умолчанию) | `FileBackedTasksManager` | `tasktracker-data.csv` в рабочей директории |
| `memory`              | `InMemoryTaskManager`    | только в оперативной памяти процесса  |
| `postgres`            | `JdbcTaskManager`        | таблица `tasks` в PostgreSQL          |

```bash
TASKTRACKER_STORAGE=memory java -jar target/task-tracker.jar
TASKTRACKER_STORAGE=postgres java -jar target/task-tracker.jar
```

## Подключение к PostgreSQL

1. Поднимите PostgreSQL (локально или в Docker) и создайте базу:

   ```bash
   docker run --name tasktracker-db -e POSTGRES_PASSWORD=postgres \
     -e POSTGRES_DB=tasktracker -p 5432:5432 -d postgres:16
   ```

2. Примените схему:

   ```bash
   psql -h localhost -U postgres -d tasktracker -f src/main/resources/schema.sql
   ```

3. При отличии от значений по умолчанию (`localhost:5432/tasktracker`, пользователь/пароль
   `postgres`/`postgres`) задайте переменные окружения:

   ```bash
   export TASKTRACKER_DB_URL=jdbc:postgresql://localhost:5432/tasktracker
   export TASKTRACKER_DB_USER=postgres
   export TASKTRACKER_DB_PASSWORD=postgres
   ```

   Креды сознательно не хранятся в файле в репозитории — только через переменные окружения.

4. Запустите с `TASKTRACKER_STORAGE=postgres`.

`JdbcTaskManagerTest` использует ту же конфигурацию: если база недоступна, тест
помечается как aborted/skipped, а не роняет сборку — так `mvn test` работает и без
поднятого Postgres.

### Схема данных

`Task`/`Epic`/`Subtask` хранятся в одной таблице `tasks` с дискриминатором `kind`
(single table inheritance) — то же представление, что использовал CSV-формат
`FileBackedTasksManager`, просто источник истины теперь база:

```
tasks(id SERIAL PK, kind, title, description, status, epic_id REFERENCES tasks(id) ON DELETE CASCADE)
```

Удаление эпика каскадно удаляет его подзадачи на уровне БД (`ON DELETE CASCADE`).
Статус эпика не хранится независимо — пересчитывается по статусам подзадач при
каждом создании/обновлении/удалении подзадачи (`EpicStatusCalculator`, общий для
in-memory и JDBC реализаций).

## Что было исправлено при подготовке к БД

Прежняя версия (плоский `src/`, без Maven) содержала несколько багов, которые
всплыли бы при переносе на БД, поэтому исправлены сейчас:

- Загрузка файла падала на первой же подзадаче: `Subtask` создавался с `epic=null`,
  а `createSubtask` требовал непустой `Epic`. Теперь загрузка идёт в два прохода
  (сначала эпики, потом подзадачи), и `Subtask` физически не может существовать без `Epic`.
- При загрузке из файла все id перевыдавались заново, из-за чего сохранённая история
  просмотров переставала совпадать с реальными задачами. Добавлены `restore*`-методы,
  которые сохраняют исходный id и продвигают счётчик.
- CSV-парсинг был наивным `split(",")` и ломался на запятой в названии/описании.
  Добавлено полноценное экранирование (кавычки, `""`).
- Удаление эпика не удаляло его подзадачи (in-memory) — теперь удаляются каскадно,
  как это и происходит в PostgreSQL через `ON DELETE CASCADE`.
- `clearAllStorage()` не чистил историю просмотров, оставляя висячие ссылки.
- `TaskManager` был интерфейсом с default-методами-заглушками на весь контракт —
  реализация могла молча ничего не делать. Теперь методы абстрактные.
- В консольном меню создание подзадачи при ненайденном эпике делало `return` из
  `main` (не позволяло продолжить работу) — вынесено в отдельный метод, `continue`
  работает как надо. Также не было пункта выхода из меню и валидации ввода `Scanner`.
- Единая формула статуса эпика (`EpicStatusCalculator`) вместо дублирования
  правила в каждой реализации хранилища.

## Возможные развития

- История просмотров у `JdbcTaskManager` пока хранится в памяти процесса, не в БД —
  осознанное упрощение этой итерации; при необходимости выносится в отдельную таблицу.
- Пул соединений (HikariCP) вместо `DriverManager.getConnection()` на каждый вызов.
- Приоритизация задач по времени (`LocalDateTime`/`Duration`, `TreeSet`) и HTTP API.
