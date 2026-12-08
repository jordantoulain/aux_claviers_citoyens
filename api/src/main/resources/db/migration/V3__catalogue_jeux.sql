-- Bannière des jeux (récupérée depuis une base de données publique de jeux vidéo)
ALTER TABLE jeu ADD COLUMN url_banniere VARCHAR(500);

-- Source de recherche de jeux choisie par chaque administrateur
ALTER TABLE utilisateur ADD COLUMN source_catalogue VARCHAR(20) NOT NULL DEFAULT 'STEAM';
