CREATE TABLE users (
    id UUID PRIMARY KEY,
    cognito_sub TEXT NOT NULL UNIQUE,
    display_name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE careers (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    current_season_id UUID,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE coaches (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL UNIQUE REFERENCES careers (id),
    name TEXT NOT NULL,
    background TEXT NOT NULL,
    reputation INTEGER NOT NULL
);

CREATE TABLE conferences (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    name TEXT NOT NULL
);

CREATE TABLE teams (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    conference_id UUID NOT NULL REFERENCES conferences (id),
    name TEXT NOT NULL,
    prestige INTEGER NOT NULL CHECK (prestige BETWEEN 1 AND 7),
    nil_budget INTEGER NOT NULL,
    strength_rating INTEGER NOT NULL,
    user_controlled BOOLEAN NOT NULL
);

CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    coach_id UUID NOT NULL REFERENCES coaches (id),
    team_id UUID NOT NULL REFERENCES teams (id),
    start_year INTEGER NOT NULL,
    end_year INTEGER,
    security INTEGER NOT NULL
);

CREATE TABLE seasons (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    year INTEGER NOT NULL,
    phase TEXT NOT NULL,
    user_team_id UUID NOT NULL REFERENCES teams (id)
);

ALTER TABLE careers
    ADD CONSTRAINT careers_current_season_fk
    FOREIGN KEY (current_season_id) REFERENCES seasons (id);

CREATE TABLE players (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    team_id UUID REFERENCES teams (id),
    slot INTEGER NOT NULL,
    name TEXT NOT NULL,
    position TEXT NOT NULL,
    class_year TEXT NOT NULL,
    finishing INTEGER NOT NULL,
    midrange INTEGER NOT NULL,
    three_rating INTEGER NOT NULL,
    playmaking INTEGER NOT NULL,
    handle INTEGER NOT NULL,
    rebound INTEGER NOT NULL,
    perimeter_defense INTEGER NOT NULL,
    interior_defense INTEGER NOT NULL,
    stamina INTEGER NOT NULL,
    iq INTEGER NOT NULL,
    potential INTEGER NOT NULL,
    morale INTEGER NOT NULL,
    minutes INTEGER NOT NULL,
    origin TEXT NOT NULL,
    departure_reason TEXT
);

CREATE INDEX players_career_team_idx ON players (career_id, team_id);

CREATE TABLE games (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    season_id UUID NOT NULL REFERENCES seasons (id),
    day_index INTEGER NOT NULL,
    home_team_id UUID NOT NULL REFERENCES teams (id),
    away_team_id UUID NOT NULL REFERENCES teams (id),
    home_score INTEGER,
    away_score INTEGER,
    counts_in_standings BOOLEAN NOT NULL,
    user_coached BOOLEAN NOT NULL,
    engine TEXT,
    seed BIGINT NOT NULL,
    highlights JSONB,
    opponent_box JSONB,
    pace TEXT,
    shot_profile TEXT,
    defense TEXT
);

CREATE INDEX games_career_season_day_idx ON games (career_id, season_id, day_index);

CREATE TABLE player_game_stats (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    game_id UUID NOT NULL REFERENCES games (id),
    player_id UUID NOT NULL REFERENCES players (id),
    minutes INTEGER NOT NULL,
    points INTEGER NOT NULL,
    rebounds INTEGER NOT NULL,
    assists INTEGER NOT NULL,
    steals INTEGER NOT NULL,
    blocks INTEGER NOT NULL,
    turnovers INTEGER NOT NULL,
    fgm INTEGER NOT NULL,
    fga INTEGER NOT NULL,
    tpm INTEGER NOT NULL,
    tpa INTEGER NOT NULL,
    ftm INTEGER NOT NULL,
    fta INTEGER NOT NULL,
    UNIQUE (game_id, player_id)
);

CREATE INDEX player_game_stats_player_idx ON player_game_stats (player_id);

CREATE TABLE events (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    season_id UUID NOT NULL REFERENCES seasons (id),
    seq INTEGER NOT NULL,
    kind TEXT NOT NULL,
    status TEXT NOT NULL,
    game_id UUID REFERENCES games (id),
    day_index INTEGER NOT NULL,
    UNIQUE (season_id, seq)
);

CREATE INDEX events_season_seq_idx ON events (season_id, seq);

CREATE TABLE prospects (
    id UUID PRIMARY KEY,
    career_id UUID NOT NULL REFERENCES careers (id),
    season_id UUID NOT NULL REFERENCES seasons (id),
    name TEXT NOT NULL,
    position TEXT NOT NULL,
    interest INTEGER NOT NULL,
    pitch_preference TEXT NOT NULL,
    scholarship_state TEXT NOT NULL,
    ratings_revealed BOOLEAN NOT NULL DEFAULT FALSE,
    finishing INTEGER NOT NULL,
    midrange INTEGER NOT NULL,
    three_rating INTEGER NOT NULL,
    playmaking INTEGER NOT NULL,
    handle INTEGER NOT NULL,
    rebound INTEGER NOT NULL,
    perimeter_defense INTEGER NOT NULL,
    interior_defense INTEGER NOT NULL,
    stamina INTEGER NOT NULL,
    iq INTEGER NOT NULL,
    potential INTEGER NOT NULL
);

CREATE TABLE commands (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users (id),
    career_id UUID REFERENCES careers (id),
    idempotency_key TEXT NOT NULL,
    response_body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (career_id, idempotency_key),
    UNIQUE (user_id, idempotency_key)
);
