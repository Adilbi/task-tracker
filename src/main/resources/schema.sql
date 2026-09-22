-- Схема хранилища задач для PostgreSQL.
-- Task/Epic/Subtask сознательно лежат в одной таблице с дискриминатором kind
-- (single table inheritance) - все три сущности делят один и тот же набор
-- базовых полей, а подзадача дополнительно ссылается на родительский эпик.
--
-- Применить:
--   psql -h localhost -U postgres -d tasktracker -f src/main/resources/schema.sql

CREATE TABLE IF NOT EXISTS tasks (
    id          SERIAL PRIMARY KEY,
    kind        VARCHAR(16) NOT NULL CHECK (kind IN ('TASK', 'EPIC', 'SUBTASK')),
    title       VARCHAR(255) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    status      VARCHAR(16) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'IN_PROGRESS', 'DONE')),
    epic_id     INTEGER REFERENCES tasks (id) ON DELETE CASCADE,

    -- epic_id обязателен только для подзадач, и не может указывать сам на себя.
    CONSTRAINT chk_epic_id_matches_kind CHECK (
        (kind = 'SUBTASK' AND epic_id IS NOT NULL AND epic_id <> id)
        OR (kind <> 'SUBTASK' AND epic_id IS NULL)
    )
);

CREATE INDEX IF NOT EXISTS idx_tasks_epic_id ON tasks (epic_id);
CREATE INDEX IF NOT EXISTS idx_tasks_kind ON tasks (kind);