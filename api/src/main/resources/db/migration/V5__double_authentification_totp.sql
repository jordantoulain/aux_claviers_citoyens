-- Double authentification TOTP (RFC 6238) des comptes administrateurs
ALTER TABLE utilisateur ADD COLUMN totp_active BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE utilisateur ADD COLUMN totp_secret VARCHAR(255);
ALTER TABLE utilisateur ADD COLUMN totp_secret_en_attente VARCHAR(255);
ALTER TABLE utilisateur ADD COLUMN totp_dernier_pas BIGINT;

-- Codes de secours à usage unique (empreintes SHA-256)
CREATE TABLE utilisateur_code_secours (
    utilisateur_id UUID NOT NULL REFERENCES utilisateur (id) ON DELETE CASCADE,
    code_hache VARCHAR(64) NOT NULL,
    PRIMARY KEY (utilisateur_id, code_hache)
);
