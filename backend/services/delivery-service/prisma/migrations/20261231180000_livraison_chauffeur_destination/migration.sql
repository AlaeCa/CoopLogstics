-- Colonnes facultatives : les livraisons existantes restent valides
ALTER TABLE "livraison"
  ADD COLUMN "chauffeur_id" TEXT,
  ADD COLUMN "destination_libelle" TEXT,
  ADD COLUMN "destination_ville" TEXT,
  ADD COLUMN "destination_latitude" DOUBLE PRECISION,
  ADD COLUMN "destination_longitude" DOUBLE PRECISION,
  ADD COLUMN "destination_contact" TEXT;

CREATE INDEX "livraison_chauffeur_id_idx" ON "livraison"("chauffeur_id");
