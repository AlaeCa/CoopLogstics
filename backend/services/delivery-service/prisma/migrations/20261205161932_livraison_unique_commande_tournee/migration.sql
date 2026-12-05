/*
  Warnings:

  - A unique constraint covering the columns `[commande_id,tournee_id]` on the table `livraison` will be added. If there are existing duplicate values, this will fail.

*/
-- CreateIndex
CREATE UNIQUE INDEX "livraison_commande_id_tournee_id_key" ON "livraison"("commande_id", "tournee_id");
