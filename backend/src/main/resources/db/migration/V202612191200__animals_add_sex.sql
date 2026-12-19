ALTER TABLE animals
    ADD COLUMN sex VARCHAR(10),
    ADD CONSTRAINT chk_animals_sex CHECK (sex IN ('MALE', 'FEMALE'));
