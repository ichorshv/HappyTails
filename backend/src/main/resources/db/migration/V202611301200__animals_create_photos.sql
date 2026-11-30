CREATE TABLE animal_photos
(
    id           BIGSERIAL PRIMARY KEY,
    animal_id    BIGINT                   NOT NULL REFERENCES animals (id) ON DELETE CASCADE,
    file_name    VARCHAR(100)             NOT NULL UNIQUE,
    content_type VARCHAR(30)              NOT NULL,
    sort_order   INTEGER                  NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_animal_photos_animal ON animal_photos (animal_id, sort_order);
