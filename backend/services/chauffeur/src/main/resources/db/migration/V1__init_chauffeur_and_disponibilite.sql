CREATE TABLE IF NOT EXISTS chauffeur (
    id BIGSERIAL PRIMARY KEY,
    keycloak_id VARCHAR(100) NOT NULL UNIQUE,
    nom VARCHAR(150) NOT NULL,
    telephone VARCHAR(30) NOT NULL,
    numero_permis VARCHAR(50) NOT NULL UNIQUE,
    statut VARCHAR(30) NOT NULL
);

CREATE TABLE IF NOT EXISTS disponibilite (
    id BIGSERIAL PRIMARY KEY,
    chauffeur_id BIGINT NOT NULL,
    date_debut TIMESTAMP NOT NULL,
    date_fin TIMESTAMP NOT NULL,
    statut VARCHAR(30) NOT NULL,
    CONSTRAINT fk_disponibilite_chauffeur FOREIGN KEY (chauffeur_id) REFERENCES chauffeur(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_chauffeur_keycloak_id ON chauffeur(keycloak_id);
CREATE INDEX IF NOT EXISTS idx_chauffeur_numero_permis ON chauffeur(numero_permis);
CREATE INDEX IF NOT EXISTS idx_disponibilite_chauffeur_id ON disponibilite(chauffeur_id);
CREATE INDEX IF NOT EXISTS idx_disponibilite_dates ON disponibilite(date_debut, date_fin);
