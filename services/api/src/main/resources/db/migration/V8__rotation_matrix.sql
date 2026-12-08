CREATE TABLE rotation_lineups (
    id uuid PRIMARY KEY,
    team_id uuid NOT NULL REFERENCES teams (id),
    kind varchar(20) NOT NULL,
    segment integer NOT NULL,
    player_1 uuid NOT NULL,
    player_2 uuid NOT NULL,
    player_3 uuid NOT NULL,
    player_4 uuid NOT NULL,
    player_5 uuid NOT NULL,
    CONSTRAINT rotation_lineups_kind CHECK (kind IN ('REGULATION', 'OVERTIME', 'GARBAGE')),
    CONSTRAINT rotation_lineups_segment CHECK (segment >= 0 AND segment < 20),
    CONSTRAINT rotation_lineups_team_kind_segment UNIQUE (team_id, kind, segment)
);
