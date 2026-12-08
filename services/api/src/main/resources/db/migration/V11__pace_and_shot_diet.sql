ALTER TABLE teams
    ALTER COLUMN pace TYPE INTEGER
    USING (
        CASE pace
            WHEN 'SLOW' THEN 1
            WHEN 'NEUTRAL' THEN 5
            WHEN 'FAST' THEN 10
        END
    );

ALTER TABLE teams
    ALTER COLUMN shot_profile TYPE INTEGER
    USING (
        CASE shot_profile
            WHEN 'RIM' THEN 1
            WHEN 'BALANCED' THEN 5
            WHEN 'THREE' THEN 10
        END
    );

ALTER TABLE teams RENAME COLUMN shot_profile TO shot_diet;

ALTER TABLE teams
    ADD CONSTRAINT teams_pace_range CHECK (pace BETWEEN 1 AND 10);

ALTER TABLE teams
    ADD CONSTRAINT teams_shot_diet_range CHECK (shot_diet BETWEEN 1 AND 10);
