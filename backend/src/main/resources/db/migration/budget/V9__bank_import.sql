-- Import de relevés : chaque opération bancaire vue est enregistrée une fois (importée, ignorée ou rapprochée),
-- par son empreinte seulement (ni libellé ni référence bancaire), pour ne jamais l'importer deux fois.
CREATE TABLE bank_operation
(
    household_id UUID         NOT NULL,
    fingerprint  VARCHAR(120) NOT NULL,
    status       VARCHAR(10)  NOT NULL, -- IMPORTED, IGNORED, MATCHED
    expense_id   UUID,                  -- dépense créée ou rapprochée
    income_id    UUID,                  -- rentrée créée ou rapprochée
    operated_on  DATE         NOT NULL,
    recorded_at  TIMESTAMPTZ  NOT NULL,
    PRIMARY KEY (household_id, fingerprint)
);
CREATE INDEX bank_operation_expense ON bank_operation (expense_id) WHERE expense_id IS NOT NULL;
CREATE INDEX bank_operation_income ON bank_operation (income_id) WHERE income_id IS NOT NULL;

-- Catégorie apprise par marchand : la dernière choisie à l'import l'emporte.
CREATE TABLE category_rule
(
    household_id UUID        NOT NULL,
    kind         VARCHAR(10) NOT NULL, -- EXPENSE ou INCOME
    merchant_key VARCHAR(60) NOT NULL,
    category_id  UUID        NOT NULL REFERENCES category (id) ON DELETE CASCADE,
    PRIMARY KEY (household_id, kind, merchant_key)
);
