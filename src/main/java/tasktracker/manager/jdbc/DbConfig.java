package tasktracker.manager.jdbc;

/**
 * Параметры подключения к PostgreSQL. По умолчанию читаются из переменных окружения,
 * чтобы креды не попадали в код/репозиторий (см. README):
 *   TASKTRACKER_DB_URL      jdbc:postgresql://localhost:5432/tasktracker
 *   TASKTRACKER_DB_USER     postgres
 *   TASKTRACKER_DB_PASSWORD postgres
 */
public record DbConfig(String url, String user, String password) {

    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/tasktracker";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASSWORD = "postgres";

    public static DbConfig fromEnvironmentOrDefaults() {
        return new DbConfig(
                env("TASKTRACKER_DB_URL", DEFAULT_URL),
                env("TASKTRACKER_DB_USER", DEFAULT_USER),
                env("TASKTRACKER_DB_PASSWORD", DEFAULT_PASSWORD)
        );
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}