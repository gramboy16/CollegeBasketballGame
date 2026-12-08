-- A finished season sits the morning after its last event. V9 left those saves on day 0.
UPDATE seasons AS season
SET current_day = done.day_index + 1
FROM (
    SELECT season_id, MAX(day_index) AS day_index
    FROM events
    GROUP BY season_id
) AS done
WHERE season.id = done.season_id
  AND NOT EXISTS (
      SELECT 1
      FROM events AS pending
      WHERE pending.season_id = season.id
        AND pending.status = 'PENDING'
  );
