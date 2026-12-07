-- Задание 1: таблица журнала изменений
create table if not exists change_log (
    id           serial PRIMARY KEY,
    change_type  VARCHAR(10)  NOT NULL,   -- INSERT / UPDATE / DELETE
    entity_class VARCHAR(50)  NOT NULL,   -- Customer / CustomerOrder
    entity_id    BIGINT       NOT NULL,   -- id изменённой сущности
    details      TEXT,                    -- суть изменения (значения полей)
    created_at   TIMESTAMP    NOT NULL DEFAULT now()
);
