-- BiblioTech : schéma PostgreSQL (14+) + données de démo
-- Usage : exécuter dans pgAdmin (Query Tool) sur la base "bibliotech"
DROP TABLE IF EXISTS emprunt;
DROP TABLE IF EXISTS etudiant;
DROP TABLE IF EXISTS livre;

CREATE TABLE livre (
    id                      BIGSERIAL    PRIMARY KEY,
    titre                   VARCHAR(255) NOT NULL CHECK (btrim(titre) <> ''),
    auteur                  VARCHAR(255) NOT NULL CHECK (btrim(auteur) <> ''),
    annee_publication       INTEGER      NOT NULL CHECK (annee_publication >= 1500),
    exemplaires_total       INTEGER      NOT NULL CHECK (exemplaires_total >= 0),
    exemplaires_disponibles INTEGER      NOT NULL,
    CONSTRAINT ck_livre_dispo_max CHECK (exemplaires_disponibles <= exemplaires_total)
);

CREATE TABLE etudiant (
    id              BIGSERIAL    PRIMARY KEY,
    numero_etudiant VARCHAR(8)   NOT NULL UNIQUE CHECK (numero_etudiant ~ '^[A-Z]{2}[0-9]{6}$'),
    nom             VARCHAR(100) NOT NULL,
    prenom          VARCHAR(100) NOT NULL,
    email           VARCHAR(255) NOT NULL CHECK (position('@' in email) > 0)
);

CREATE TABLE emprunt (
    id                    BIGSERIAL   PRIMARY KEY,
    livre_id              BIGINT      NOT NULL REFERENCES livre(id),
    etudiant_id           BIGINT      NOT NULL REFERENCES etudiant(id),
    date_emprunt          DATE        NOT NULL,
    date_retour_prevue    DATE        NOT NULL,
    date_retour_effective DATE,
    statut                VARCHAR(20) NOT NULL CHECK (statut IN ('EN_COURS', 'RENDU')),
    CONSTRAINT ck_emprunt_dates CHECK (date_retour_prevue >= date_emprunt)
);

-- 5 livres de démo
INSERT INTO livre (titre, auteur, annee_publication, exemplaires_total, exemplaires_disponibles) VALUES
    ('Effective Java',               'Joshua Bloch',       2018, 1, 1),
    ('Clean Code',                   'Robert C. Martin',   2008, 3, 2),
    ('Java Concurrency in Practice', 'Brian Goetz',        2006, 2, 1),
    ('Design Patterns',              'Erich Gamma et al.', 1994, 2, 2),
    ('Les Misérables',               'Victor Hugo',        1862, 4, 4);

-- 3 étudiants
INSERT INTO etudiant (numero_etudiant, nom, prenom, email) VALUES
    ('ET123456', 'Martin', 'Alice', 'alice.martin@etu.univ.fr'),
    ('ET234567', 'Durand', 'Bob',   'bob.durand@etu.univ.fr'),
    ('ET345678', 'Benali', 'Inès',  'ines.benali@etu.univ.fr');

-- 1 emprunt en cours, 1 en retard, 1 rendu
INSERT INTO emprunt (livre_id, etudiant_id, date_emprunt, date_retour_prevue, date_retour_effective, statut) VALUES
    (2, 1, CURRENT_DATE - 5,  CURRENT_DATE + 9,  NULL,              'EN_COURS'),
    (3, 2, CURRENT_DATE - 30, CURRENT_DATE - 9,  NULL,              'EN_COURS'),
    (4, 3, CURRENT_DATE - 40, CURRENT_DATE - 26, CURRENT_DATE - 20, 'RENDU');