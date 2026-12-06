CREATE TABLE league_teams (
    name TEXT PRIMARY KEY,
    conference TEXT NOT NULL,
    prestige INTEGER NOT NULL CHECK (prestige BETWEEN 1 AND 7),
    sort_order INTEGER NOT NULL UNIQUE
);

INSERT INTO league_teams (name, conference, prestige, sort_order) VALUES
    ('Lakehaven State', 'Lakes Conference', 5, 0),
    ('Red Clay', 'Lakes Conference', 3, 1),
    ('Iron Range Tech', 'Lakes Conference', 2, 2),
    ('St. Brigid', 'Lakes Conference', 6, 3),
    ('Miller County', 'Lakes Conference', 3, 4),
    ('North Glass', 'Lakes Conference', 4, 5),
    ('Port Ada', 'Lakes Conference', 2, 6),
    ('Calumet College', 'Lakes Conference', 4, 7),
    ('Whiteoak', 'Lakes Conference', 3, 8),
    ('Hearth University', 'Lakes Conference', 5, 9);
