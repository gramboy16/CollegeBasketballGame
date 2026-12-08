ALTER TABLE seasons
    ADD COLUMN opens_on DATE;

ALTER TABLE seasons
    ADD COLUMN current_day INTEGER NOT NULL DEFAULT 0;

-- First Tuesday of November of that season's year. Same rule as SeasonSchedule.opensOn.
-- Display metadata for an existing save: games.day_index and events are left as they are.
UPDATE seasons
SET opens_on = make_date(year, 11, 1)
    + ((2 - EXTRACT(ISODOW FROM make_date(year, 11, 1))::integer + 7) % 7);

-- An in-progress save sits on the morning of its next event. Games and events stay put.
UPDATE seasons AS season
SET current_day = pending.day_index
FROM (
    SELECT season_id, MIN(day_index) AS day_index
    FROM events
    WHERE status = 'PENDING'
    GROUP BY season_id
) AS pending
WHERE season.id = pending.season_id;

ALTER TABLE seasons
    ALTER COLUMN opens_on SET NOT NULL;
