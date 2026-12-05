CREATE TABLE commande_import (
 cooperative_id bigint NOT NULL REFERENCES cooperative(id),
 external_key varchar(80) NOT NULL,
 fingerprint char(64) NOT NULL,
 commande_id bigint UNIQUE REFERENCES commande(id),
 PRIMARY KEY (cooperative_id, external_key)
);
CREATE TABLE commande_creneau (
 commande_id bigint PRIMARY KEY REFERENCES commande(id),
 collecte_debut timestamptz NOT NULL,
 collecte_fin timestamptz NOT NULL,
 livraison_debut timestamptz NOT NULL,
 livraison_fin timestamptz NOT NULL,
 CHECK (collecte_debut < collecte_fin AND collecte_fin <= livraison_debut AND livraison_debut < livraison_fin)
);
