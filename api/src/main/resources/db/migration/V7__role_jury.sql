-- Rôles des comptes du back-office : les comptes existants restent administrateurs.
ALTER TABLE utilisateur ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'ADMIN';
ALTER TABLE utilisateur ADD CONSTRAINT ck_utilisateur_role CHECK (role IN ('ADMIN', 'JURY'));

-- Tournois attribués à un compte jury
CREATE TABLE jury_tournoi (
    id_utilisateur UUID NOT NULL REFERENCES utilisateur (id) ON DELETE CASCADE,
    id_tournoi UUID NOT NULL REFERENCES tournoi (id) ON DELETE CASCADE,
    PRIMARY KEY (id_utilisateur, id_tournoi)
);

CREATE INDEX idx_jury_tournoi_tournoi ON jury_tournoi (id_tournoi);
