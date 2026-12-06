CREATE TABLE reclamation_decision (
 reclamation_id bigint PRIMARY KEY REFERENCES reclamation(id),
 statut varchar(30) NOT NULL CHECK (statut IN ('RESOLUE','REJETEE')),
 motif varchar(1000), auteur varchar(100) NOT NULL, date_decision timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE justificatif (
 id uuid PRIMARY KEY, reclamation_id bigint NOT NULL REFERENCES reclamation(id),
 cooperative_id bigint NOT NULL REFERENCES cooperative(id), media_type text NOT NULL,
 taille integer NOT NULL CHECK(taille BETWEEN 1 AND 1048576), date_depot timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX justificatif_reclamation ON justificatif(reclamation_id,cooperative_id);
CREATE TABLE justificatif_objet (
 id uuid PRIMARY KEY REFERENCES justificatif(id) ON DELETE CASCADE, contenu bytea NOT NULL CHECK(octet_length(contenu) BETWEEN 1 AND 1048576)
);
