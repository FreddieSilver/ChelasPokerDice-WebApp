-- Delete schema if it exists to start fresh
DROP SCHEMA IF EXISTS dbo CASCADE;

-- Create the schema dbo
CREATE SCHEMA IF NOT EXISTS dbo;

-- 1. USERS
CREATE TABLE dbo.users
(
    id                  SERIAL PRIMARY KEY,
    name                VARCHAR(255)        NOT NULL,
    email               VARCHAR(255) UNIQUE NOT NULL,
    password_validation VARCHAR(255)        NOT NULL,
    balance             INT DEFAULT 100
);

-- 2. TOKENS
CREATE TABLE dbo.tokens
(
    token_validation VARCHAR(256) PRIMARY KEY,
    user_id          INT REFERENCES dbo.users (id) ON DELETE CASCADE,
    created_at       TIMESTAMP NOT NULL,
    last_used_at     TIMESTAMP NOT NULL
);

-- 3. LOBBIES
CREATE TABLE dbo.lobbies
(
    id             SERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    description    TEXT         NOT NULL,
    owner_id       INT          NOT NULL REFERENCES dbo.users (id),
    expected_users INT          NOT NULL CHECK (expected_users >= 2 AND expected_users <= 6),
    rounds         INT          NOT NULL CHECK (rounds >= 1 AND rounds < 60),
    time_per_round INT          NOT NULL CHECK (time_per_round BETWEEN 30 AND 180),
    created_at     TIMESTAMP    NOT NULL
);

-- 4. LOBBY PLAYERS (Join Table)
CREATE TABLE dbo.lobby_players
(
    lobby_id  INT NOT NULL REFERENCES dbo.lobbies(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id) ON DELETE CASCADE,
    PRIMARY KEY (lobby_id, player_id)
);

-- 5. MATCHES
CREATE TABLE dbo.matches
(
    id            SERIAL PRIMARY KEY,
    lobby_id      INT NOT NULL REFERENCES dbo.lobbies(id),
    status        VARCHAR(20) NOT NULL, -- 'PARTICIPATION', 'ACTIVE', etc.
    current_round INT NOT NULL,
    created_at    TIMESTAMP NOT NULL
);

-- 6. ROUNDS
CREATE TABLE dbo.rounds
(
    id           SERIAL PRIMARY KEY,
    match_id     INT NOT NULL REFERENCES dbo.matches(id) ON DELETE CASCADE,
    round_number INT NOT NULL,
    total_ante   INT NOT NULL,
    current_turn INT NOT NULL
);

-- 7. ROUND PLAYERS (Join Table for who is in the round)
CREATE TABLE dbo.round_players
(
    round_id  INT NOT NULL REFERENCES dbo.rounds(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id) ON DELETE CASCADE,
    PRIMARY KEY (round_id, player_id)
);

-- 8. ROUND WINNERS (Join Table, since List<User> implies potential ties)
CREATE TABLE dbo.round_winners
(
    round_id  INT NOT NULL REFERENCES dbo.rounds(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id) ON DELETE CASCADE,
    hand      VARCHAR(50) NOT NULL,
    PRIMARY KEY (round_id, player_id)
);

-- 9. TURNS
CREATE TABLE dbo.turns
(
    id          SERIAL PRIMARY KEY,
    round_id    INT NOT NULL REFERENCES dbo.rounds(id) ON DELETE CASCADE,
    player_id   INT NOT NULL REFERENCES dbo.users(id),
    turn_number INT NOT NULL
);

-- 10. DICE ROLLS
CREATE TABLE dbo.dice_rolls
(
    id          SERIAL PRIMARY KEY,
    turn_id     INT NOT NULL REFERENCES dbo.turns(id) ON DELETE CASCADE,
    roll_number INT NOT NULL,
    faces       TEXT[] NOT NULL -- Stored as array, e.g. {'ACE', 'KING', 'TEN'}
);

-- 11. INVITATIONS
CREATE TABLE dbo.invitations
(
    code       VARCHAR(255) PRIMARY KEY,
    created_at TIMESTAMP NOT NULL
);

-- 12. PLAYER STATS
CREATE TABLE dbo.player_stats
(
    player_id      INT PRIMARY KEY REFERENCES dbo.users(id) ON DELETE CASCADE,
    games_played   INT NOT NULL DEFAULT 0,
    games_won      INT NOT NULL DEFAULT 0,
    rounds_played  INT NOT NULL DEFAULT 0,
    rounds_won     INT NOT NULL DEFAULT 0,
    total_earnings INT NOT NULL DEFAULT 0
);

-- 13. MATCH RESULTS
CREATE TABLE dbo.match_results
(
    id        UUID PRIMARY KEY, -- Assumes UUID is generated in Kotlin
    match_id  INT NOT NULL REFERENCES dbo.matches(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id),
    position  INT NOT NULL,
    earnings  INT NOT NULL
);