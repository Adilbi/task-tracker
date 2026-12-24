package tasktracker.history;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import tasktracker.common.ApiException;
import tasktracker.task.Status;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

/** История просмотров без повторов: повторный просмотр поднимает запись наверх. */
@Service
@RequiredArgsConstructor
public class HistoryService {
    private static final int LIMIT = 50;

    public enum Kind {
        TASK("tasks", "task_id"),
        EPIC("epics", "epic_id");

        private final String table;
        private final String column;

        Kind(String table, String column) {
            this.table = table;
            this.column = column;
        }
    }

    /** status заполнен только у задач. */
    public record HistoryItem(Kind kind, long id, String title, Status status, Instant viewedAt) {
    }

    private final JdbcClient jdbc;

    public void record(long ownerId, Kind kind, long id) {
        int saved = jdbc.sql("""
                        INSERT INTO view_history (owner_id, %2$s, viewed_at)
                        SELECT owner_id, id, clock_timestamp() FROM %1$s WHERE id = :id AND owner_id = :owner
                        ON CONFLICT (owner_id, %2$s) DO UPDATE SET viewed_at = excluded.viewed_at
                        """.formatted(kind.table, kind.column))
                .param("id", id).param("owner", ownerId).update();
        if (saved == 0) {
            throw ApiException.notFound("Запись не найдена");
        }
    }

    public List<HistoryItem> list(long ownerId) {
        return jdbc.sql("""
                        SELECT h.task_id, coalesce(t.id, e.id) AS id, coalesce(t.title, e.title) AS title,
                               t.status, h.viewed_at
                        FROM view_history h
                        LEFT JOIN tasks t ON t.id = h.task_id
                        LEFT JOIN epics e ON e.id = h.epic_id
                        WHERE h.owner_id = :owner
                        ORDER BY h.viewed_at DESC LIMIT :limit
                        """)
                .param("owner", ownerId).param("limit", LIMIT)
                .query((rs, n) -> new HistoryItem(
                        rs.getObject("task_id") == null ? Kind.EPIC : Kind.TASK,
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("status") == null ? null : Status.valueOf(rs.getString("status")),
                        rs.getObject("viewed_at", OffsetDateTime.class).toInstant()))
                .list();
    }

    public void clear(long ownerId) {
        jdbc.sql("DELETE FROM view_history WHERE owner_id = :owner").param("owner", ownerId).update();
    }
}
