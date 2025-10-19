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
INSERT INTO dbo.token (token_validation_info_id, user_id, created_at, last_used_at, expires_at) VALUES
(1, 1, NOW(), NOW(), NOW() + INTERVAL '7 days'),
(2, 2, NOW(), NOW(), NOW() + INTERVAL '30 days');

-- LOBBIES
INSERT INTO dbo.lobbies (name, description, owner_id, expected_users, rounds, time_per_round, created_at) VALUES
('Battle Arena', 'Competitive match with friends', 1, 4, 5, 60, NOW()),
('Champions Room', 'High stakes lobby', 2, 3, 3, 90, NOW());

-- MATCHES
INSERT INTO dbo.match (lobby_id, status, current_round, created_at) VALUES
(1, 'ongoing', 1, NOW()),
(2, 'waiting', 0, NOW());

-- ROUNDS
INSERT INTO dbo.round (match_id, round_number, total_ante) VALUES
(1, 1, 50),
(1, 2, 100);

-- TURNS
INSERT INTO dbo.turn (round_id, player_id, turn_number) VALUES
(1, 1, 1),
(1, 2, 2),
(2, 3, 1);

-- DICE ROLLS
INSERT INTO dbo.dice_roll (turn_id, roll_number, faces) VALUES
(1, 6, 'QUEEN,JACK,ACE,NINE,QUEEN' ),
(2, 4, 'QUEEN,JACK,ACE,NINE,QUEEN' ),
(3, 5, 'QUEEN,JACK,ACE,NINE,QUEEN' );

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