ALTER TABLE teams ADD COLUMN program_id TEXT;

UPDATE teams
SET program_id = trim(BOTH '-' FROM lower(regexp_replace(name, '[^a-zA-Z0-9]+', '-', 'g')));

ALTER TABLE teams ALTER COLUMN program_id SET NOT NULL;

ALTER TABLE teams ADD CONSTRAINT teams_program_id_shape
    CHECK (program_id ~ '^[a-z0-9]+(-[a-z0-9]+)*$' AND char_length(program_id) <= 40);

DROP TABLE league_teams;
