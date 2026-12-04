-- Clé du marchand de chaque opération importée : regroupe les dépenses restées en « Autre » pour les classer
-- d'un seul choix. Vide pour les imports passés (la clé est alors recalculée à partir du libellé de la dépense).
ALTER TABLE bank_operation ADD COLUMN merchant_key VARCHAR(60);
