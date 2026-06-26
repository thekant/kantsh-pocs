-- Runs automatically at startup via spring.sql.init.mode=always
-- Safe to re-run; IF NOT EXISTS guards prevent duplicate creation.

CREATE TABLE IF NOT EXISTS kv_records (
    primary_key  VARCHAR(50)  NOT NULL,
    sort_key     VARCHAR(50)  NOT NULL,
    value        JSONB        NOT NULL,
    expire_at    TIMESTAMP    NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_kv_records PRIMARY KEY (primary_key, sort_key)
);

-- Index on expire_at so the TTL cleanup query is fast
CREATE INDEX IF NOT EXISTS idx_kv_records_expire_at ON kv_records (expire_at)
    WHERE expire_at IS NOT NULL;
