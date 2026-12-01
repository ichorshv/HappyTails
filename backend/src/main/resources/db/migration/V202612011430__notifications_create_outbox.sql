CREATE TABLE email_outbox (
                              id              BIGSERIAL PRIMARY KEY,
                              template        VARCHAR(100)  NOT NULL,
                              recipient       VARCHAR(255)  NOT NULL,
                              parameters      JSONB         NOT NULL DEFAULT '{}'::jsonb,
                              status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
                              attempts        INT           NOT NULL DEFAULT 0,
                              next_attempt_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
                              last_error      VARCHAR(1000),
                              created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
                              sent_at         TIMESTAMPTZ
);

CREATE INDEX idx_email_outbox_pending ON email_outbox (next_attempt_at) WHERE status = 'PENDING';