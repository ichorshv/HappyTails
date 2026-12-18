-- Facebook post follows the animal's status and is retried after an error (issue #57).
-- post_id is empty until the first post succeeds.
ALTER TABLE social_post ALTER COLUMN post_id DROP NOT NULL;

-- The status the post shows now; empty while it is not on Facebook yet.
ALTER TABLE social_post ADD COLUMN posted_status VARCHAR(20);
ALTER TABLE social_post ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;
-- When to try again; empty when there is nothing to do.
ALTER TABLE social_post ADD COLUMN next_attempt_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE social_post ADD COLUMN last_error VARCHAR(1000);

-- Posts made before this change were made for animals ready for adoption
UPDATE social_post SET posted_status = 'AVAILABLE';

CREATE INDEX idx_social_post_retry ON social_post (next_attempt_at) WHERE next_attempt_at IS NOT NULL;
