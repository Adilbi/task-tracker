# Трекер задач

Веб-приложение для личных дел: доска с тремя колонками, эпики с прогрессом, сроки, приоритеты и история просмотров. У каждого пользователя свой аккаунт и свои данные.

**Стек:** Java 21, Spring Boot 4 (Web MVC, Security, Data JPA, Session), Flyway, PostgreSQL, React, TypeScript, Vite.

## Запуск на Windows

Нужны JDK 21+ и запущенный PostgreSQL. Дважды щёлкните `start.cmd` или выполните:

```powershell
.\start.cmd
```

Скрипт спросит пароль PostgreSQL, создаст базу `tasktracker`, соберёт приложение и откроет http://localhost:8080. Node.js ставить не нужно, сборка скачает его сама.

## Запуск вручную

```bash
./mvnw package -DskipTests
java -jar target/task-tracker.jar
```

| Переменная | По умолчанию |
|---|---|
| `TASKTRACKER_DB_URL` | `jdbc:postgresql://localhost:5432/tasktracker` |
| `TASKTRACKER_DB_USER` | `postgres` |
| `TASKTRACKER_DB_PASSWORD` | `postgres` |
| `TASKTRACKER_API_DOCS` | `true`, Swagger на `/swagger-ui.html` |
| `PORT` | `8080` |

Таблицы создаёт Flyway в отдельной схеме `tracker`. Таблица `public.tasks` от консольной версии не изменяется.

## Публикация в интернете

### Render, бесплатно для показа

[Развернуть на Render](https://render.com/deploy?repo=https://github.com/Adilbi/task-tracker/tree/spring-boot): сайт и база создаются по файлу `render.yaml`. Без посетителей сайт засыпает через 15 минут. Бесплатная база закрывается через 30 дней, и ещё через 14 дней данные удаляются.

### Свой сервер

Нужен сервер с Docker и домен, направленный на его адрес.

```bash
cp .env.example .env    # укажите домен и длинный пароль базы
docker compose up -d --build
```

Caddy сам получит сертификат HTTPS. Наружу открыты только порты 80 и 443. Данные лежат в томе `db`. Резервная копия:

```bash
docker compose exec db pg_dump -U postgres tasktracker > backup.sql
```

## Разработка

```bash
./mvnw spring-boot:run            # API на :8080
cd frontend && npm ci && npm run dev   # интерфейс на :5173 с мгновенным обновлением
```

Тестам бэкенда нужна отдельная база, рабочая не используется:

```bash
createdb -U postgres tasktracker_test
./mvnw test
cd frontend && npm test
```

Другой адрес тестовой базы задаёт `TASKTRACKER_TEST_DB_URL`.

## Логика

- Задача может быть самостоятельной или входить в эпик. Её можно перенести в другой эпик или отвязать.
- Статус эпика не хранится, а вычисляется по задачам: все новые или их нет → «Не начат», все готовы → «Завершён», иначе «В работе».
- Удаление эпика удаляет и его задачи.
- История не содержит повторов: повторный просмотр поднимает запись наверх.

## Устройство

```
src/main/java/tasktracker/
  account/   регистрация, вход, смена пароля
  task/      задачи и порядок на доске
  epic/      эпики и расчёт прогресса
  history/   история просмотров
  config/    безопасность и раздача страниц
src/main/resources/db/migration/   схема базы
frontend/src/                      интерфейс
```

Безопасность: пароли хранятся как BCrypt, вход через cookie с HttpOnly и защитой от CSRF, число попыток входа ограничено, чужие записи отдают 404.

## Навыки, которые прокачал на первой, консольной версии

Её код (хранение в памяти, CSV и JDBC) остался в истории Git, коммит `8fc0889`.

- **Java Core / ООП** — наследование (`Task` → `Epic`/`Subtask`), полиморфизм, работа с коллекциями (`HashMap`, `ArrayList`), свои `equals`/`hashCode`, enum'ы, кастомные unchecked-исключения
- **Структуры данных** — сам написал историю просмотров на двусвязном списке + хэш-карте (без `java.util.LinkedList`), чтобы добавление/удаление было за O(1)
- **Файлы** — `java.nio.file` (`Path`, `Files`), свой CSV-формат с экранированием кавычек, чтобы не ломался на запятых в тексте
- **JDBC** — впервые подключился к PostgreSQL напрямую через `java.sql` (без ORM), `PreparedStatement`, `ResultSet`, генерация id через `RETURN_GENERATED_KEYS`. Пул соединений пока не делал, коннект открывается на каждый запрос — знаю, что для продакшена нужен HikariCP, но для учебного проекта решил не усложнять
- **SQL** — написал DDL-схему с `FOREIGN KEY ... ON DELETE CASCADE`, `CHECK`-ограничениями
- **Maven** — настроил `pom.xml` с нуля (до этого был просто IntelliJ-модуль без сборщика), подключил зависимости, собрал runnable fat-jar через `shade-plugin`
- **JUnit 5** — писал тесты на менеджеры, разобрался с `@TempDir` для файловых тестов и `Assumptions.abort()`, чтобы тест на БД не валил сборку, если Postgres не поднят
- **Git/GitHub** — первый раз выкладывал проект через `gh` CLI прямо из терминала, а не руками через сайт
