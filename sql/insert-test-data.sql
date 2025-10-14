-- USERS
INSERT INTO dbo.users (name, email, password_validation, balance) VALUES
('Alice',   'alice@example.com',   'hashed_pwd_1', 200),
('Bob',     'bob@example.com',     'hashed_pwd_2', 150),
('Charlie', 'charlie@example.com', 'hashed_pwd_3', 100),
('Diana',   'diana@example.com',   'hashed_pwd_4', 100);

-- TOKEN VALIDATION INFO
INSERT INTO dbo.token_validation_info (validation_info) VALUES
('session_token'),
('refresh_token');

-- TOKENS
INSERT INTO dbo.token (token_validation_info_id, user_id, created_at, last_used_at) VALUES
(1, 1, NOW(), NOW()),
(2, 2, NOW(), NOW());

-- LOBBIES
INSERT INTO dbo.lobbies (name, description, owner_id, expected_users, rounds, time_per_round) VALUES
('Battle Arena', 'Competitive match with friends', 1, 4, 5, 60),
('Champions Room', 'High stakes lobby', 2, 3, 3, 90);

-- MATCHES
INSERT INTO dbo.match (lobby_id, status, current_round, created_at) VALUES
(1, 'ongoing', 1, NOW()),
(2, 'waiting', 0, NOW());

-- MATCH PLAYERS
INSERT INTO dbo.match_player (match_id, player_id, final_balance, is_active) VALUES
(1, 1, 0, TRUE),
(1, 2, 0, TRUE),
(1, 3, 0, TRUE);

-- ROUNDS
INSERT INTO dbo.round (match_id, round_number) VALUES
(1, 1),
(1, 2);

-- TURNS
INSERT INTO dbo.turn (round_id, player_id, turn_number) VALUES
(1, 1, 1),
(1, 2, 2),
(2, 3, 1);

-- DICE ROLLS
INSERT INTO dice_roll (turn_id, roll_number) VALUES
(1, 6),
(2, 4),
(3, 5);

-- INVITATIONS
INSERT INTO dbo.invitation (code, created_by, created_at, used_by, used_at) VALUES
('INV-ABC-123', 1, NOW(), 2, NOW()),
('INV-XYZ-456', 2, NOW(), NULL, NULL);

-- PLAYER STATS
INSERT INTO dbo.player_stats (player_id, games_played, games_won, rounds_played, rounds_won, total_earnings) VALUES
(1, 10, 3, 50, 15, 500),
(2, 8, 2, 40, 10, 300),
(3, 5, 1, 20, 5, 200);

-- MATCH RESULTS
INSERT INTO dbo.match_result (id, match_id, player_id, position, earnings) VALUES
(gen_random_uuid(), 1, 1, 1, 200),
(gen_random_uuid(), 1, 2, 2, 100),
(gen_random_uuid(), 1, 3, 3, 50);