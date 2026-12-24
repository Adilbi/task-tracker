CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(254) NOT NULL UNIQUE,
    name          VARCHAR(80)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE epics (
    id          BIGSERIAL PRIMARY KEY,
    owner_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL,
    description TEXT         NOT NULL,
    color       VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    UNIQUE (id, owner_id)
);
CREATE INDEX idx_epics_owner ON epics (owner_id);

CREATE TABLE tasks (
    id          BIGSERIAL PRIMARY KEY,
    owner_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    epic_id     BIGINT,
    title       VARCHAR(200) NOT NULL,
    description TEXT         NOT NULL,
    status      VARCHAR(16)  NOT NULL CHECK (status IN ('NEW', 'IN_PROGRESS', 'DONE')),
    priority    VARCHAR(16)  NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    due_date    DATE,
    position    INTEGER      NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    -- составной ключ не даёт привязать задачу к чужому эпику
    FOREIGN KEY (epic_id, owner_id) REFERENCES epics (id, owner_id) ON DELETE CASCADE
);
CREATE INDEX idx_tasks_board ON tasks (owner_id, status, position);
CREATE INDEX idx_tasks_epic ON tasks (epic_id);

CREATE TABLE view_history (
    id        BIGSERIAL PRIMARY KEY,
    owner_id  BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    task_id   BIGINT REFERENCES tasks (id) ON DELETE CASCADE,
    epic_id   BIGINT REFERENCES epics (id) ON DELETE CASCADE,
    viewed_at TIMESTAMPTZ NOT NULL,
    CHECK (num_nonnulls(task_id, epic_id) = 1),
    UNIQUE (owner_id, task_id),
    UNIQUE (owner_id, epic_id)
);
CREATE INDEX idx_history_task ON view_history (task_id);
CREATE INDEX idx_history_epic ON view_history (epic_id);

-- Таблицы Spring Session: вход сохраняется после перезапуска сервера
CREATE TABLE spring_session (
    primary_id            CHAR(36) NOT NULL PRIMARY KEY,
    session_id            CHAR(36) NOT NULL UNIQUE,
    creation_time         BIGINT   NOT NULL,
    last_access_time      BIGINT   NOT NULL,
    max_inactive_interval INT      NOT NULL,
    expiry_time           BIGINT   NOT NULL,
    principal_name        VARCHAR(100)
);
CREATE INDEX idx_session_expiry ON spring_session (expiry_time);
CREATE INDEX idx_session_principal ON spring_session (principal_name);

CREATE TABLE spring_session_attributes (
    session_primary_id CHAR(36)     NOT NULL REFERENCES spring_session (primary_id) ON DELETE CASCADE,
    attribute_name     VARCHAR(200) NOT NULL,
    attribute_bytes    BYTEA        NOT NULL,
    PRIMARY KEY (session_primary_id, attribute_name)
);
