-- One Facebook post per animal (issue #45): written when the animal is first published.
CREATE TABLE social_post
(
    id         BIGSERIAL PRIMARY KEY,
    animal_id  BIGINT                   NOT NULL UNIQUE REFERENCES animals (id) ON DELETE CASCADE,
    post_id    VARCHAR(100)             NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
