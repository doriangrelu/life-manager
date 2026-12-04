-- Classement (v0.19.0). Dépense importée telle que proposée avec un doute (« à vérifier ») : elle reste dans les
-- opérations à classer jusqu'à ce qu'un membre confirme ou corrige son commerçant.
ALTER TABLE bank_operation ADD COLUMN to_review BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX bank_operation_to_review ON bank_operation (household_id) WHERE to_review;

-- Bilan de chaque import : propositions de catégorie faites et gardées telles quelles (taux de réussite).
CREATE TABLE import_feedback
(
    id           UUID PRIMARY KEY,
    household_id UUID        NOT NULL,
    imported_at  TIMESTAMPTZ NOT NULL,
    proposed     INTEGER     NOT NULL CHECK (proposed > 0),
    accepted     INTEGER     NOT NULL CHECK (accepted >= 0 AND accepted <= proposed)
);
CREATE INDEX import_feedback_household ON import_feedback (household_id, imported_at DESC);
