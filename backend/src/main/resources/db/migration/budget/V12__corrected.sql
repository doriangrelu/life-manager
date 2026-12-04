-- Classement (v0.20.0) : dépense importée dont la catégorie a été choisie ou corrigée à la main.
-- Elle compte double dans l'apprentissage du petit modèle local.
ALTER TABLE bank_operation ADD COLUMN corrected BOOLEAN NOT NULL DEFAULT FALSE;
