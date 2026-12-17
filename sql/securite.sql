-- =====================================================================
-- BiblioTech TP3 : tables de sécurité + comptes de démonstration
-- À exécuter dans pgAdmin (Query Tool) sur la base "bibliotech",
-- APRÈS schema.sql.
-- Mot de passe de démonstration des 3 comptes : "secret" (hash BCrypt ci-dessous).
-- =====================================================================

DROP TABLE IF EXISTS utilisateur_role;
DROP TABLE IF EXISTS utilisateur;

-- Utilisateur = la dimension AUTHENTIFICATION (login, mot de passe, rôles).
-- Etudiant reste l'entité MÉTIER. Lien optionnel : NULL pour un bibliothécaire.
CREATE TABLE utilisateur (
    id          BIGSERIAL    PRIMARY KEY,
    login       VARCHAR(64)  UNIQUE NOT NULL,
    password    VARCHAR(255) NOT NULL,                      -- hash BCrypt, jamais le mot de passe en clair
    etudiant_id BIGINT       UNIQUE REFERENCES etudiant(id), -- NULL pour les bibliothécaires
    actif       BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE utilisateur_role (
    utilisateur_id BIGINT      NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    role           VARCHAR(20) NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    PRIMARY KEY (utilisateur_id, role)
);

-- 1 admin (bibliothécaire, sans étudiant) + 2 étudiants
INSERT INTO utilisateur (login, password, etudiant_id) VALUES
    ('admin', '$2a$10$F94DzQ1jw23lVKva5uTSV..hkGGPOXjTA/ZJUZcCYOR7IIPAs.UG2', NULL),
    ('alice', '$2a$10$Ot2D8gJGvF3eqfLE4M7AHexS/CTydiYhV3l3YJvQiQZ/rd/8sVNyK',
              (SELECT id FROM etudiant WHERE numero_etudiant = 'ET123456')),
    ('bob',   '$2a$10$xwKPl4mHqQSBhvQrYXMVCOUK2vI.RqJCaEW/XXEp3gJ1sqxfsdCfK',
              (SELECT id FROM etudiant WHERE numero_etudiant = 'ET234567'));

INSERT INTO utilisateur_role (utilisateur_id, role)
SELECT id, 'ADMIN' FROM utilisateur WHERE login = 'admin'
UNION ALL SELECT id, 'USER' FROM utilisateur WHERE login = 'admin'
UNION ALL SELECT id, 'USER' FROM utilisateur WHERE login = 'alice'
UNION ALL SELECT id, 'USER' FROM utilisateur WHERE login = 'bob';

-- Exercice 6 : colonne de version pour le verrouillage optimiste (@Version sur Livre)
ALTER TABLE livre ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- Vérification
SELECT u.id, u.login, u.etudiant_id, u.actif, string_agg(r.role, ', ') AS roles
FROM utilisateur u JOIN utilisateur_role r ON r.utilisateur_id = u.id
GROUP BY u.id ORDER BY u.id;