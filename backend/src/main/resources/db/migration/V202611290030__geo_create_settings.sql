CREATE TABLE geo_settings
(
    id              BIGINT           PRIMARY KEY,
    shelter_lat     DOUBLE PRECISION NOT NULL,
    shelter_lon     DOUBLE PRECISION NOT NULL,
    max_distance_km DOUBLE PRECISION NOT NULL,
    CONSTRAINT chk_geo_settings_lat CHECK (shelter_lat BETWEEN -90 AND 90),
    CONSTRAINT chk_geo_settings_lon CHECK (shelter_lon BETWEEN -180 AND 180),
    CONSTRAINT chk_geo_settings_distance CHECK (max_distance_km > 0)
);

CREATE TABLE geo_allowed_municipalities
(
    settings_id  BIGINT       NOT NULL REFERENCES geo_settings (id) ON DELETE CASCADE,
    municipality VARCHAR(100) NOT NULL,
    PRIMARY KEY (settings_id, municipality)
);

INSERT INTO geo_settings (id, shelter_lat, shelter_lon, max_distance_km)
VALUES (1, 42.6977, 23.3219, 50);

INSERT INTO geo_allowed_municipalities (settings_id, municipality)
VALUES (1, 'Столична'),
       (1, 'Божурище');