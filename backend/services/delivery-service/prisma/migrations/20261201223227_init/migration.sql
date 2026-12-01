-- CreateEnum
CREATE TYPE "StatutLivraison" AS ENUM ('EN_ATTENTE', 'EN_COURS', 'LIVREE', 'ECHEC');

-- CreateEnum
CREATE TYPE "TypeIncident" AS ENUM ('CLIENT_ABSENT', 'ADRESSE_INTROUVABLE', 'COLIS_ENDOMMAGE', 'REFUS_CLIENT', 'AUTRE');

-- CreateEnum
CREATE TYPE "StatutIncident" AS ENUM ('OUVERT', 'EN_TRAITEMENT', 'RESOLU');

-- CreateEnum
CREATE TYPE "TypeNotification" AS ENUM ('STATUT_LIVRAISON', 'INCIDENT', 'INFORMATION');

-- CreateEnum
CREATE TYPE "StatutNotification" AS ENUM ('EN_ATTENTE', 'ENVOYEE', 'ECHEC');

-- CreateTable
CREATE TABLE "livraison" (
    "id" SERIAL NOT NULL,
    "commande_id" BIGINT NOT NULL,
    "tournee_id" BIGINT NOT NULL,
    "statut" "StatutLivraison" NOT NULL DEFAULT 'EN_ATTENTE',
    "date_livraison" TIMESTAMP(3),
    "date_creation" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "date_maj" TIMESTAMP(3) NOT NULL,

    CONSTRAINT "livraison_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "preuve_livraison" (
    "id" SERIAL NOT NULL,
    "livraison_id" INTEGER NOT NULL,
    "signature_url" TEXT,
    "photo_url" TEXT,
    "date_validation" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "latitude" DOUBLE PRECISION NOT NULL,
    "longitude" DOUBLE PRECISION NOT NULL,

    CONSTRAINT "preuve_livraison_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "incident" (
    "id" SERIAL NOT NULL,
    "livraison_id" INTEGER,
    "type" "TypeIncident" NOT NULL,
    "description" TEXT,
    "date_signalement" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "statut" "StatutIncident" NOT NULL DEFAULT 'OUVERT',

    CONSTRAINT "incident_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "position_gps" (
    "id" SERIAL NOT NULL,
    "tournee_id" BIGINT NOT NULL,
    "latitude" DOUBLE PRECISION NOT NULL,
    "longitude" DOUBLE PRECISION NOT NULL,
    "horodatage" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "position_gps_pkey" PRIMARY KEY ("id")
);

-- CreateTable
CREATE TABLE "notification" (
    "id" SERIAL NOT NULL,
    "utilisateur_id" TEXT NOT NULL,
    "type" "TypeNotification" NOT NULL,
    "message" TEXT NOT NULL,
    "statut" "StatutNotification" NOT NULL DEFAULT 'EN_ATTENTE',
    "date_envoi" TIMESTAMP(3),

    CONSTRAINT "notification_pkey" PRIMARY KEY ("id")
);

-- CreateIndex
CREATE INDEX "livraison_commande_id_idx" ON "livraison"("commande_id");

-- CreateIndex
CREATE INDEX "livraison_tournee_id_idx" ON "livraison"("tournee_id");

-- CreateIndex
CREATE INDEX "preuve_livraison_livraison_id_idx" ON "preuve_livraison"("livraison_id");

-- CreateIndex
CREATE INDEX "incident_livraison_id_idx" ON "incident"("livraison_id");

-- CreateIndex
CREATE INDEX "position_gps_tournee_id_horodatage_idx" ON "position_gps"("tournee_id", "horodatage");

-- CreateIndex
CREATE INDEX "notification_utilisateur_id_idx" ON "notification"("utilisateur_id");

-- AddForeignKey
ALTER TABLE "preuve_livraison" ADD CONSTRAINT "preuve_livraison_livraison_id_fkey" FOREIGN KEY ("livraison_id") REFERENCES "livraison"("id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "incident" ADD CONSTRAINT "incident_livraison_id_fkey" FOREIGN KEY ("livraison_id") REFERENCES "livraison"("id") ON DELETE SET NULL ON UPDATE CASCADE;
