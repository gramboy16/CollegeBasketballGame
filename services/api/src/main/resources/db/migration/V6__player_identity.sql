ALTER TABLE players
    ADD COLUMN hometown TEXT,
    ADD COLUMN state TEXT,
    ADD COLUMN height INTEGER,
    ADD COLUMN weight INTEGER,
    ADD COLUMN wingspan INTEGER,
    ADD COLUMN recruiting_rank INTEGER;

UPDATE players
SET hometown = CASE position
        WHEN 'PG' THEN 'Indianapolis'
        WHEN 'SG' THEN 'Chicago'
        WHEN 'SF' THEN 'Atlanta'
        WHEN 'PF' THEN 'Houston'
        ELSE 'Los Angeles'
    END,
    state = CASE position
        WHEN 'PG' THEN 'IN'
        WHEN 'SG' THEN 'IL'
        WHEN 'SF' THEN 'GA'
        WHEN 'PF' THEN 'TX'
        ELSE 'CA'
    END,
    height = CASE position
        WHEN 'PG' THEN 74
        WHEN 'SG' THEN 76
        WHEN 'SF' THEN 79
        WHEN 'PF' THEN 81
        ELSE 83
    END,
    weight = CASE position
        WHEN 'PG' THEN 180
        WHEN 'SG' THEN 195
        WHEN 'SF' THEN 215
        WHEN 'PF' THEN 230
        ELSE 250
    END,
    wingspan = CASE position
        WHEN 'PG' THEN 76
        WHEN 'SG' THEN 78
        WHEN 'SF' THEN 81
        WHEN 'PF' THEN 83
        ELSE 85
    END;

ALTER TABLE players ALTER COLUMN hometown SET NOT NULL;
ALTER TABLE players ALTER COLUMN state SET NOT NULL;
ALTER TABLE players ALTER COLUMN height SET NOT NULL;
ALTER TABLE players ALTER COLUMN weight SET NOT NULL;
ALTER TABLE players ALTER COLUMN wingspan SET NOT NULL;

ALTER TABLE players ADD CONSTRAINT players_hometown_present
    CHECK (char_length(hometown) > 0);
ALTER TABLE players ADD CONSTRAINT players_state_code
    CHECK (state ~ '^[A-Z]{2}$');
ALTER TABLE players ADD CONSTRAINT players_size_positive
    CHECK (height > 0 AND weight > 0 AND wingspan > 0);
ALTER TABLE players ADD CONSTRAINT players_recruiting_rank_positive
    CHECK (recruiting_rank IS NULL OR recruiting_rank > 0);
