CREATE TABLE utilisateur (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    mot_de_passe VARCHAR(255) NOT NULL,
    nom VARCHAR(120)
);

CREATE TABLE jeu (
    id UUID PRIMARY KEY,
    titre VARCHAR(150) NOT NULL UNIQUE,
    url_image VARCHAR(500)
);

CREATE TABLE evenement (
    id UUID PRIMARY KEY,
    libelle VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE bareme (
    id_jeu UUID NOT NULL REFERENCES jeu(id) ON DELETE CASCADE,
    id_evenement UUID NOT NULL REFERENCES evenement(id) ON DELETE CASCADE,
    points INTEGER NOT NULL,
    PRIMARY KEY (id_jeu, id_evenement)
);

CREATE TABLE tournoi (
    id UUID PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    statut BOOLEAN NOT NULL DEFAULT FALSE,
    date_debut DATE,
    date_fin DATE,
    nb_equipes INTEGER NOT NULL CHECK (nb_equipes >= 2),
    id_jeu UUID NOT NULL REFERENCES jeu(id)
);

CREATE TABLE equipe (
    id UUID PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    url_image VARCHAR(500),
    points INTEGER NOT NULL DEFAULT 0,
    id_tournoi UUID NOT NULL REFERENCES tournoi(id) ON DELETE CASCADE
);

CREATE TABLE joueur (
    id UUID PRIMARY KEY,
    tagname VARCHAR(100) NOT NULL UNIQUE,
    url_avatar VARCHAR(500)
);

CREATE TABLE appartenir (
    id_equipe UUID NOT NULL REFERENCES equipe(id) ON DELETE CASCADE,
    id_joueur UUID NOT NULL REFERENCES joueur(id) ON DELETE CASCADE,
    PRIMARY KEY (id_equipe, id_joueur)
);

CREATE TABLE round (
    id UUID PRIMARY KEY,
    numero INTEGER NOT NULL,
    id_tournoi UUID NOT NULL REFERENCES tournoi(id) ON DELETE CASCADE
);

CREATE TABLE matchs (
    id UUID PRIMARY KEY,
    numero INTEGER NOT NULL,
    id_round UUID NOT NULL REFERENCES round(id) ON DELETE CASCADE
);

CREATE TABLE participer (
    id_match UUID NOT NULL REFERENCES matchs(id) ON DELETE CASCADE,
    id_equipe UUID NOT NULL REFERENCES equipe(id) ON DELETE CASCADE,
    score INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (id_match, id_equipe)
);

CREATE INDEX idx_tournoi_jeu ON tournoi(id_jeu);
CREATE INDEX idx_equipe_tournoi ON equipe(id_tournoi);
CREATE INDEX idx_round_tournoi ON round(id_tournoi);
CREATE INDEX idx_matchs_round ON matchs(id_round);
