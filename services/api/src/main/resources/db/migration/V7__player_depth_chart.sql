ALTER TABLE players
    ADD COLUMN chart_position varchar(255),
    ADD COLUMN chart_string integer;

WITH ranked AS (
    SELECT
        id,
        position,
        row_number() OVER (
            PARTITION BY team_id, position
            ORDER BY minutes DESC, slot ASC
        ) AS depth
    FROM players
    WHERE team_id IS NOT NULL
)
UPDATE players AS player
SET
    chart_position = ranked.position,
    chart_string = ranked.depth::integer
FROM ranked
WHERE player.id = ranked.id
  AND ranked.depth <= 3;

ALTER TABLE players
    ADD CONSTRAINT players_chart_position
        CHECK (chart_position IS NULL OR chart_position IN ('PG', 'SG', 'SF', 'PF', 'C'));
ALTER TABLE players
    ADD CONSTRAINT players_chart_string
        CHECK (chart_string IS NULL OR chart_string BETWEEN 1 AND 3);
ALTER TABLE players
    ADD CONSTRAINT players_chart_pair
        CHECK (
            (chart_position IS NULL AND chart_string IS NULL)
            OR (chart_position IS NOT NULL AND chart_string IS NOT NULL)
        );
