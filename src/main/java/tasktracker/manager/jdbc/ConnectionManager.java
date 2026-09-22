package tasktracker.manager.jdbc;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Открывает новое соединение на каждый вызов. Для учебного/портфолио-проекта
 * этого достаточно; при реальной нагрузке здесь уместен пул соединений (HikariCP).
 */
public class ConnectionManager {
    private final DbConfig config;

    public ConnectionManager(DbConfig config) {
        this.config = config;
    }

    public Connection getConnection() {
        try {
            return DriverManager.getConnection(config.url(), config.user(), config.password());
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось подключиться к базе данных: " + config.url(), e);
        }
    }
}