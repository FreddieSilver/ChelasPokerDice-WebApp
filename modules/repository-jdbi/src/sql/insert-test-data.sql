-- USERS
INSERT INTO dbo.users (name, email, password_validation, balance) VALUES
    ('admin',   'admin@admin.com',     '$2a$10$y3zgD0zQvSdTIFWqxnO8uOxdh04h2k3A5YUWNJtHbJOQjOwkK08Hy',  9999),
    ('Alice',   'alice@example.com',   'hashed_pwd_1', 200),
    ('Bob',     'bob@example.com',     'hashed_pwd_2', 150),
    ('Charlie', 'charlie@example.com', 'hashed_pwd_3', 100),
    ('Diana',   'diana@example.com',   'hashed_pwd_4', 100);

-- TOKENS
-- Removed 'expires_at' to match the Token.kt class and Schema
INSERT INTO dbo.tokens (token_validation, user_id, created_at, last_used_at) VALUES
    ('token_hash_1', 1, NOW(), NOW()),
    ('token_hash_2', 2, NOW(), NOW());

-- LOBBIES
INSERT INTO dbo.lobbies (name, description, owner_id, expected_users, rounds, time_per_round, created_at) VALUES
    ('Battle Arena',   'Competitive match with friends', 1, 4, 5, 60, NOW()),
    ('Champions Room', 'High stakes lobby',              2, 3, 3, 90, NOW());

-- LOBBY PLAYERS (Optional: If you want these users to be "sitting" in the lobby)
INSERT INTO dbo.lobby_players (lobby_id, player_id) VALUES
    (1, 1), -- Admin is in Battle Arena
    (1, 2), -- Alice is in Battle Arena
    (2, 2); -- Alice is also in Champions Room

-- MATCHES
-- Changed table 'match' -> 'matches'
INSERT INTO dbo.matches (lobby_id, status, current_round, created_at) VALUES
    (1, 'ACTIVE', 1, NOW()),  -- Changed 'ongoing' to standard enum string if needed
    (2, 'PARTICIPATION', 0, NOW());

-- ROUNDS
-- Changed table 'round' -> 'rounds'
INSERT INTO dbo.rounds (match_id, round_number, total_ante, current_turn) VALUES
    (1, 1, 50, 4),
    (1, 2, 150, 2);

-- TURNS
-- Changed table 'turn' -> 'turns'
INSERT INTO dbo.turns (round_id, player_id, turn_number) VALUES
    (1, 1, 1),
    (1, 2, 2),
    (2, 3, 1);

-- DICE ROLLS
-- Changed table 'dice_roll' -> 'dice_rolls'
-- Changed string 'QUEEN,JACK' -> Array format '{QUEEN,JACK}'
INSERT INTO dbo.dice_rolls (turn_id, roll_number, faces) VALUES
    (1, 6, '{QUEEN,JACK,ACE,NINE,QUEEN}'),
    (2, 4, '{QUEEN,JACK,ACE,NINE,QUEEN}'),
    (3, 5, '{QUEEN,JACK,ACE,NINE,QUEEN}');

-- INVITATIONS
-- Changed table 'invitation' -> 'invitations'
INSERT INTO dbo.invitations (code, created_at) VALUES
    ('invite', NOW());

-- PLAYER STATS
INSERT INTO dbo.player_stats (player_id, games_played, games_won, rounds_played, rounds_won, total_earnings) VALUES
    (1, 10, 3, 50, 15, 500),
    (2, 8, 2, 40, 10, 300),
    (3, 5, 1, 20, 5, 200);

-- MATCH RESULTS
-- Changed table 'match_result' -> 'match_results'
INSERT INTO dbo.match_results (id, match_id, player_id, position, earnings) VALUES
    (gen_random_uuid(), 1, 1, 1, 200),
    (gen_random_uuid(), 1, 2, 2, 100),
    (gen_random_uuid(), 1, 3, 3, 50);