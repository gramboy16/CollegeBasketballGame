ALTER TABLE teams ADD COLUMN pace TEXT;
ALTER TABLE teams ADD COLUMN shot_profile TEXT;
ALTER TABLE teams ADD COLUMN defense TEXT;

UPDATE teams AS team
SET pace = game.pace,
    shot_profile = game.shot_profile,
    defense = game.defense
FROM games AS game
WHERE game.user_coached
  AND game.pace IS NOT NULL
  AND team.user_controlled
  AND (game.home_team_id = team.id OR game.away_team_id = team.id);

UPDATE teams SET pace = 'NEUTRAL' WHERE pace IS NULL;
UPDATE teams SET shot_profile = 'BALANCED' WHERE shot_profile IS NULL;
UPDATE teams SET defense = 'DROP' WHERE defense IS NULL;

ALTER TABLE teams ALTER COLUMN pace SET NOT NULL;
ALTER TABLE teams ALTER COLUMN shot_profile SET NOT NULL;
ALTER TABLE teams ALTER COLUMN defense SET NOT NULL;

ALTER TABLE games DROP COLUMN pace;
ALTER TABLE games DROP COLUMN shot_profile;
ALTER TABLE games DROP COLUMN defense;
