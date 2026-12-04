INSERT INTO jeu (id, titre, url_image) VALUES
    ('11111111-1111-1111-1111-111111111111', 'League of Legends', 'https://cdn.akamai.steamstatic.com/steam/apps/570/header.jpg'),
    ('22222222-2222-2222-2222-222222222222', 'Rocket League', 'https://cdn.akamai.steamstatic.com/steam/apps/252950/header.jpg'),
    ('33333333-3333-3333-3333-333333333333', 'Fortnite', 'https://www.freetogame.com/g/57/thumbnail.jpg');

INSERT INTO evenement (id, libelle) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Match gagné'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Match nul'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Match perdu'),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'Pentakill');

INSERT INTO bareme (id_jeu, id_evenement, points) VALUES
    ('11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 3),
    ('11111111-1111-1111-1111-111111111111', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 1),
    ('11111111-1111-1111-1111-111111111111', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 0),
    ('11111111-1111-1111-1111-111111111111', 'dddddddd-dddd-dddd-dddd-dddddddddddd', 1),
    ('22222222-2222-2222-2222-222222222222', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 3),
    ('22222222-2222-2222-2222-222222222222', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 1),
    ('22222222-2222-2222-2222-222222222222', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 0);

INSERT INTO tournoi (id, nom, statut, date_debut, date_fin, nb_equipes, id_jeu) VALUES
    ('44444444-4444-4444-4444-444444444444', 'Tournoi CND Bordeaux', TRUE, DATE '2026-04-07', DATE '2026-04-08', 4, '22222222-2222-2222-2222-222222222222');

INSERT INTO equipe (id, nom, url_image, points, id_tournoi) VALUES
    ('55555555-5555-5555-5555-555555555551', 'Escadron Alpha', 'https://api.dicebear.com/9.x/identicon/svg?seed=alpha', 3, '44444444-4444-4444-4444-444444444444'),
    ('55555555-5555-5555-5555-555555555552', 'Brigade Cyber', 'https://api.dicebear.com/9.x/identicon/svg?seed=cyber', 0, '44444444-4444-4444-4444-444444444444');

INSERT INTO joueur (id, tagname, url_avatar) VALUES
    ('66666666-6666-6666-6666-666666666661', 'Sentinel01', 'https://api.dicebear.com/9.x/avataaars/svg?seed=Sentinel01'),
    ('66666666-6666-6666-6666-666666666662', 'ValkyrieFR', 'https://api.dicebear.com/9.x/avataaars/svg?seed=ValkyrieFR'),
    ('66666666-6666-6666-6666-666666666663', 'CipherX', 'https://api.dicebear.com/9.x/avataaars/svg?seed=CipherX'),
    ('66666666-6666-6666-6666-666666666664', 'HorizonZero', 'https://api.dicebear.com/9.x/avataaars/svg?seed=HorizonZero');

INSERT INTO appartenir (id_equipe, id_joueur) VALUES
    ('55555555-5555-5555-5555-555555555551', '66666666-6666-6666-6666-666666666661'),
    ('55555555-5555-5555-5555-555555555551', '66666666-6666-6666-6666-666666666662'),
    ('55555555-5555-5555-5555-555555555552', '66666666-6666-6666-6666-666666666663'),
    ('55555555-5555-5555-5555-555555555552', '66666666-6666-6666-6666-666666666664');

INSERT INTO round (id, numero, id_tournoi) VALUES
    ('77777777-7777-7777-7777-777777777771', 1, '44444444-4444-4444-4444-444444444444');

INSERT INTO matchs (id, numero, id_round) VALUES
    ('88888888-8888-8888-8888-888888888881', 1, '77777777-7777-7777-7777-777777777771');

INSERT INTO participer (id_match, id_equipe, score) VALUES
    ('88888888-8888-8888-8888-888888888881', '55555555-5555-5555-5555-555555555551', 3),
    ('88888888-8888-8888-8888-888888888881', '55555555-5555-5555-5555-555555555552', 1);
