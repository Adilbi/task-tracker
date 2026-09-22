package tasktracker.manager;

import tasktracker.manager.jdbc.ConnectionManager;
import tasktracker.manager.jdbc.DbConfig;
import tasktracker.manager.jdbc.JdbcTaskManager;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Точка сборки менеджеров. Три взаимозаменяемых реализации TaskManager
 * (память / файл / PostgreSQL) собираются здесь одинаковым образом, поэтому
 * переключение хранилища - это выбор фабричного метода, а не правка бизнес-логики.
 */
public final class Managers {

    private Managers() {
    }

    public static TaskManager getDefaultInMemory() {
        return new InMemoryTaskManager(getDefaultHistory());
    }

    public static TaskManager getFileBacked(Path filePath) {
        if (Files.exists(filePath)) {
            return FileBackedTasksManager.loadFromFile(filePath);
        }
        return new FileBackedTasksManager(filePath, getDefaultHistory());
    }

    public static TaskManager getJdbc() {
        return getJdbc(DbConfig.fromEnvironmentOrDefaults());
    }

    public static TaskManager getJdbc(DbConfig config) {
        return new JdbcTaskManager(new ConnectionManager(config), getDefaultHistory());
    }

    public static HistoryManager getDefaultHistory() {
        return new InMemoryHistoryManager();
    }
}