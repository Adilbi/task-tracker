package tasktracker.manager;

import tasktracker.Task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * История просмотров: двусвязный список для порядка + хэш-карта id -> узел,
 * что даёт O(1) на добавление/удаление конкретной задачи из истории.
 */
public class InMemoryHistoryManager implements HistoryManager {

    private static class Node {
        Task item;
        Node prev;
        Node next;

        Node(Task item) {
            this.item = item;
        }
    }

    private Node head;
    private Node tail;
    private final Map<Integer, Node> nodeMap = new HashMap<>();

    @Override
    public void add(Task task) {
        int taskId = task.getId();
        Node oldNode = nodeMap.get(taskId);
        if (oldNode != null) {
            removeNode(oldNode);
        }
        Node newNode = linkLast(task);
        nodeMap.put(taskId, newNode);
    }

    @Override
    public void remove(int id) {
        Node node = nodeMap.remove(id);
        removeNode(node);
    }

    @Override
    public void clear() {
        head = null;
        tail = null;
        nodeMap.clear();
    }

    @Override
    public List<Task> getHistory() {
        List<Task> tasks = new ArrayList<>();
        Node current = head;
        while (current != null) {
            tasks.add(current.item);
            current = current.next;
        }
        return tasks;
    }

    private Node linkLast(Task task) {
        Node newNode = new Node(task);
        if (head == null) {
            head = newNode;
            tail = newNode;
        } else {
            tail.next = newNode;
            newNode.prev = tail;
            tail = newNode;
        }
        return newNode;
    }

    private void removeNode(Node node) {
        if (node == null) {
            return;
        }

        Node prev = node.prev;
        Node next = node.next;

        if (prev == null) {
            head = next;
        } else {
            prev.next = next;
        }

        if (next == null) {
            tail = prev;
        } else {
            next.prev = prev;
        }

        node.prev = null;
        node.next = null;
        node.item = null;
    }
}