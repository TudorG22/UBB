-- Run against the existing socialnetwork database from Lab 5/6.
CREATE TABLE IF NOT EXISTS friend_requests (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    to_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(10) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    date TIMESTAMP NOT NULL,
    CHECK (from_id <> to_id)
);

-- A pending invitation is unique for the unordered pair of users.
CREATE UNIQUE INDEX IF NOT EXISTS friend_requests_pending_pair
    ON friend_requests (LEAST(from_id, to_id), GREATEST(from_id, to_id))
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS friend_requests_recipient ON friend_requests (to_id, date DESC);
