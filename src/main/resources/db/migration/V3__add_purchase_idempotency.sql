ALTER TABLE purchases
    ADD COLUMN idempotency_key VARCHAR(100);

ALTER TABLE purchases
    ADD COLUMN request_fingerprint VARCHAR(64);

CREATE UNIQUE INDEX uq_purchases_idempotency_key
    ON purchases (idempotency_key);

ALTER TABLE purchases
    ADD CONSTRAINT chk_purchases_idempotency_pair
    CHECK (
        (idempotency_key IS NULL AND request_fingerprint IS NULL)
        OR (idempotency_key IS NOT NULL AND request_fingerprint IS NOT NULL)
    );
