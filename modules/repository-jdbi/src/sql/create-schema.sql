--Delete if exists
DROP SCHEMA IF EXISTS dbo CASCADE;

-- Create the schema dbo
CREATE SCHEMA IF NOT EXISTS dbo;

-- Create table for users in the dbo schema
CREATE TABLE dbo.users
(
    id                  SERIAL PRIMARY KEY,
    name                VARCHAR(255)        NOT NULL,
    email               VARCHAR(255) UNIQUE NOT NULL,
    password_validation VARCHAR(255)        NOT NULL,
    balance             INT                DEFAULT 100
);

create table dbo.Tokens
(
    token_validation VARCHAR(256) primary key,
    user_id          int references dbo.Users (id),
    created_at       bigint not null,
    last_used_at     bigint not null
);

-- Create table for lobbies in the dbo schema
CREATE TABLE dbo.lobbies
(
    id             SERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    description    TEXT         NOT NULL,
    owner_id   INT          NOT NULL,
    expected_users INT          NOT NULL CHECK (expected_users > 2 AND expected_users <= 6),
    rounds         INT          NOT NULL CHECK (rounds >= 1 AND rounds < 60),
    time_per_round INT          NOT NULL CHECK (time_per_round BETWEEN 30 AND 180),
    created_at     TIMESTAMP    NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES dbo.users (id)
);

CREATE TABLE dbo.lobby_players
(
    lobby_id INT NOT NULL REFERENCES dbo.lobbies(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id) ON DELETE CASCADE,
    PRIMARY KEY (lobby_id, player_id)
);

-- Create table for time slots in the dbo schema
CREATE TABLE dbo.match
(
    id                  SERIAL PRIMARY KEY,
    lobby_id            INT NOT NULL REFERENCES dbo.lobbies(id),
    status              VARCHAR(20) NOT NULL,
    current_round       INT NOT NULL,
    created_at          TIMESTAMP NOT NULL
);

CREATE TABLE dbo.match_players
(
    match_id INT NOT NULL REFERENCES dbo.match(id) ON DELETE CASCADE,
    player_id INT NOT NULL REFERENCES dbo.users(id) ON DELETE CASCADE,
    PRIMARY KEY (match_id, player_id)
);

CREATE TABLE dbo.round (
    id SERIAL PRIMARY KEY,
    match_id INT NOT NULL REFERENCES dbo.match(id),
    round_number INT NOT NULL,
    total_Ante INT NOT NULL
);

CREATE TABLE dbo.winner(
    round_id INT NOT NULL REFERENCES dbo.round(id) ,
    player_id INT NOT NULL REFERENCES dbo.users(id),
    amount_won INT NOT NULL,
    PRIMARY KEY (round_id, player_id)
);

CREATE TABLE dbo.turn (
    id SERIAL PRIMARY KEY,
    round_id INT NOT NULL REFERENCES dbo.round(id) ,
    player_id INT NOT NULL REFERENCES dbo.users(id),
    turn_number INT NOT NULL
);

CREATE TABLE dice_roll (
    turn_id INT NOT NULL REFERENCES dbo.turn(id),
    roll_number INT NOT NULL,
    dice_value1 INT NOT NULL,
    dice_value2 INT NOT NULL,
    dice_value3 INT NOT NULL,
    dice_value4 INT NOT NULL,
    dice_value5 INT NOT NULL
);

CREATE TABLE dbo.invitation (
    code VARCHAR(255) PRIMARY KEY,
    created_by INT NOT NULL REFERENCES dbo.users(id),
    created_at TIMESTAMP NOT NULL,
    used_by INT REFERENCES dbo.users(id),
    used_at TIMESTAMP
);

CREATE TABLE dbo.token_validation_info (
    id SERIAL PRIMARY KEY,
    validation_info VARCHAR(255) NOT NULL
);

CREATE TABLE dbo.token (
    id SERIAL PRIMARY KEY,
    token_validation_info_id INT NOT NULL REFERENCES dbo.token_validation_info(id),
    user_id INT NOT NULL REFERENCES dbo.users(id),
    created_at TIMESTAMP NOT NULL,
    last_used_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL
);

CREATE TABLE dbo.player_stats (
    player_id INT PRIMARY KEY NOT NULL REFERENCES dbo.users(id),
    games_played INT NOT NULL,
    games_won INT NOT NULL,
    rounds_played INT NOT NULL,
    rounds_won INT NOT NULL,
    total_earnings INT NOT NULL
);

CREATE TABLE dbo.match_result (
    id UUID PRIMARY KEY,
    match_id INT NOT NULL REFERENCES dbo.match(id),
    player_id INT NOT NULL REFERENCES dbo.users(id),
    position INT NOT NULL,
    earnings INT NOT NULL
);
