CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(60)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE boards (
    id         BIGSERIAL PRIMARY KEY,
    owner_id   BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name       VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_boards_owner ON boards (owner_id);

CREATE TABLE tasks (
    id          BIGSERIAL PRIMARY KEY,
    board_id    BIGINT        NOT NULL REFERENCES boards (id) ON DELETE CASCADE,
    title       VARCHAR(120)  NOT NULL,
    description VARCHAR(2000),
    status      VARCHAR(20)   NOT NULL,
    priority    VARCHAR(10)   NOT NULL,
    due_date    DATE,
    position    INT           NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_tasks_board_status ON tasks (board_id, status, position);
