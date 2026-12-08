-- Clés API des bases de données de jeux saisies depuis l'administration (chiffrées en AES-256-GCM)
CREATE TABLE parametre_catalogue (
    cle VARCHAR(50) PRIMARY KEY,
    valeur_chiffree VARCHAR(2000) NOT NULL,
    modifie_le TIMESTAMP WITH TIME ZONE NOT NULL
);
