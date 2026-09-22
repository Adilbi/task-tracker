package tasktracker.manager.jdbc;

/**
 * Оборачивает SQLException в unchecked-исключение, чтобы TaskManager
 * оставался единым контрактом независимо от реализации хранилища.
 */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}