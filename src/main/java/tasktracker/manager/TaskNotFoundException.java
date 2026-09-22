package tasktracker.manager;

/**
 * Бросается при попытке обновить задачу/эпик/подзадачу, которых нет в хранилище.
 * Для операций удаления и точечного получения по id используется не исключение,
 * а булев результат/{@code null} — это естественно ложится на semantics SQL DELETE/SELECT.
 */
public class TaskNotFoundException extends RuntimeException {
    public TaskNotFoundException(String message) {
        super(message);
    }
}