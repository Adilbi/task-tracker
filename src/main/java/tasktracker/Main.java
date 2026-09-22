package tasktracker;

import tasktracker.manager.Managers;
import tasktracker.manager.TaskManager;
import tasktracker.manager.TaskNotFoundException;
import tasktracker.manager.jdbc.DataAccessException;

import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/**
 * Консольный UI. Никакой бизнес-логики здесь быть не должно - только чтение
 * ввода, вызовы TaskManager и печать результата.
 *
 * Хранилище выбирается переменной окружения TASKTRACKER_STORAGE (или системным
 * свойством -Dtasktracker.storage): memory | file (по умолчанию) | postgres.
 */
public class Main {

    public static void main(String[] args) {
        TaskManager taskManager = createTaskManager();
        Scanner sc = new Scanner(System.in);
        System.out.println("Хранилище: " + taskManager.getClass().getSimpleName());

        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("Введите номер действия: ");
            Integer choice = parseInt(sc.nextLine());
            if (choice == null) {
                System.out.println("Нужно ввести число из меню.");
                continue;
            }
            try {
                running = handleCommand(choice, sc, taskManager);
            } catch (TaskNotFoundException | IllegalArgumentException | DataAccessException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
        System.out.println("До встречи!");
    }

    private static TaskManager createTaskManager() {
        String storage = System.getProperty("tasktracker.storage",
                System.getenv().getOrDefault("TASKTRACKER_STORAGE", "file"));
        return switch (storage.toLowerCase()) {
            case "memory" -> Managers.getDefaultInMemory();
            case "postgres", "jdbc" -> Managers.getJdbc();
            default -> Managers.getFileBacked(Path.of("tasktracker-data.csv"));
        };
    }

    private static boolean handleCommand(int choice, Scanner sc, TaskManager taskManager) {
        switch (choice) {
            case 1 -> createTask(sc, taskManager);
            case 2 -> createEpic(sc, taskManager);
            case 3 -> createSubtask(sc, taskManager);
            case 4 -> printOrNotFound(taskManager.getTaskById(readId(sc, "Введите ID задачи: ")), "Задача");
            case 5 -> printOrNotFound(taskManager.getEpicById(readId(sc, "Введите ID эпика: ")), "Эпик");
            case 6 -> printOrNotFound(taskManager.getSubtaskById(readId(sc, "Введите ID подзадачи: ")), "Подзадача");
            case 7 -> printSubtasksForEpic(taskManager, readId(sc, "Введите ID эпика: "));
            case 8 -> printRemoveResult(taskManager.removeTaskById(readId(sc, "Введите ID задачи: ")), "Задача");
            case 9 -> printRemoveResult(taskManager.removeEpicById(readId(sc, "Введите ID эпика: ")), "Эпик");
            case 10 -> printRemoveResult(taskManager.removeSubtaskById(readId(sc, "Введите ID подзадачи: ")), "Подзадача");
            case 11 -> {
                taskManager.clearAllStorage();
                System.out.println("Все хранилища очищены.");
            }
            case 12 -> printAll(taskManager);
            case 13 -> printHistory(taskManager.getHistory());
            case 0 -> {
                return false;
            }
            default -> System.out.println("Нет такого пункта меню.");
        }
        return true;
    }

    private static void createTask(Scanner sc, TaskManager taskManager) {
        String title = readNonBlank(sc, "Введите задачу: ");
        String description = readLine(sc, "Введите описание задачи: ");
        taskManager.createTask(new Task(title, description));
        System.out.println("Создана задача.");
    }

    private static void createEpic(Scanner sc, TaskManager taskManager) {
        String title = readNonBlank(sc, "Введите эпик: ");
        String description = readLine(sc, "Введите описание эпика: ");
        taskManager.createEpic(new Epic(title, description));
        System.out.println("Создан эпик.");
    }

    private static void createSubtask(Scanner sc, TaskManager taskManager) {
        int epicId = readId(sc, "Введите ID эпика: ");
        Epic parentEpic = taskManager.getEpicById(epicId);
        if (parentEpic == null) {
            System.out.println("Эпик с ID " + epicId + " не найден.");
            return;
        }
        String title = readNonBlank(sc, "Название подзадачи: ");
        String description = readLine(sc, "Описание: ");
        taskManager.createSubtask(new Subtask(title, description, parentEpic));
        System.out.println("Подзадача создана и привязана к эпику \"" + parentEpic.getTitle() + "\".");
    }

    private static void printSubtasksForEpic(TaskManager taskManager, int epicId) {
        List<Subtask> epicSubtasks = taskManager.getSubtasksForEpic(epicId);
        if (epicSubtasks.isEmpty()) {
            System.out.println("Подзадач нет (или эпик не найден).");
            return;
        }
        epicSubtasks.forEach(System.out::println);
    }

    private static void printAll(TaskManager taskManager) {
        System.out.println("--- Задачи ---");
        taskManager.getAllTasks().forEach(System.out::println);
        System.out.println("--- Эпики ---");
        taskManager.getAllEpics().forEach(System.out::println);
        System.out.println("--- Подзадачи ---");
        taskManager.getAllSubtasks().forEach(System.out::println);
    }

    private static void printHistory(List<Task> history) {
        System.out.println("=== История последних просмотренных задач ===");
        if (history.isEmpty()) {
            System.out.println("История пуста. Сначала просмотрите хотя бы одну задачу.");
            return;
        }
        int index = 1;
        for (Task task : history) {
            System.out.printf("%2d) [%s] ID: %-4d | %-40s | Статус: %s%n",
                    index++, task.getType(), task.getId(), task.getTitle(), task.getStatus());
        }
    }

    private static void printOrNotFound(Task task, String entityName) {
        System.out.println(task == null ? entityName + " не найдена." : task);
    }

    private static void printRemoveResult(boolean removed, String entityName) {
        System.out.println(removed ? entityName + " удалена." : entityName + " не найдена.");
    }

    private static void printMenu() {
        System.out.println("=== Меню трекера задач ===");
        System.out.println("1  - Создать обычную задачу");
        System.out.println("2  - Создать эпик");
        System.out.println("3  - Создать подзадачу");
        System.out.println("4  - Получить задачу по ID");
        System.out.println("5  - Получить эпик по ID");
        System.out.println("6  - Получить подзадачу по ID");
        System.out.println("7  - Получить подзадачи эпика по ID");
        System.out.println("8  - Удалить задачу по ID");
        System.out.println("9  - Удалить эпик по ID");
        System.out.println("10 - Удалить подзадачу по ID");
        System.out.println("11 - Очистить хранилище");
        System.out.println("12 - Просмотр всех задач, эпиков, подзадач");
        System.out.println("13 - Просмотр последних просмотренных задач");
        System.out.println("0  - Выход");
        System.out.println("========================");
    }

    private static int readId(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            Integer value = parseInt(sc.nextLine());
            if (value != null) {
                return value;
            }
            System.out.println("Нужно ввести целое число.");
        }
    }

    private static String readNonBlank(Scanner sc, String prompt) {
        while (true) {
            String value = readLine(sc, prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("Значение не может быть пустым.");
        }
    }

    private static String readLine(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine();
    }

    private static Integer parseInt(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}