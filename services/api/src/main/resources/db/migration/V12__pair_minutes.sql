CREATE TABLE pair_minutes (
    id UUID PRIMARY KEY,
    season_id UUID NOT NULL REFERENCES seasons (id),
    player_low UUID NOT NULL REFERENCES players (id),
    player_high UUID NOT NULL REFERENCES players (id),
    minutes INTEGER NOT NULL,
    CONSTRAINT pair_minutes_order CHECK (player_low < player_high),
    CONSTRAINT pair_minutes_positive CHECK (minutes > 0),
    CONSTRAINT pair_minutes_season_pair UNIQUE (season_id, player_low, player_high)
);
