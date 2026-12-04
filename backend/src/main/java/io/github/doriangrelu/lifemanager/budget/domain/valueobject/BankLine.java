package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import io.github.doriangrelu.lifemanager.kernel.domain.validation.Require;

import java.time.LocalDate;

/**
 * Une opération lue dans un relevé bancaire.
 *
 * @param fingerprint empreinte stable d'un export à l'autre (idempotence)
 * @param amountCents montant signé en centimes : négatif = débit, positif = crédit
 * @param label       libellé lisible (marchand ou bénéficiaire)
 * @param merchantKey clé du marchand pour les règles de catégorie (minuscules, sans chiffres)
 * @param rawText     libellé complet normalisé (repérage des virements internes, jamais stocké)
 */
public record BankLine(String fingerprint, LocalDate date, long amountCents, OperationKind kind, String label,
                       String merchantKey, String rawText) {

    public BankLine {
        Require.notBlank(fingerprint, "L'empreinte");
        Require.notNull(date, "La date");
        Require.notNull(kind, "Le type");
    }

    public boolean isCredit() {
        return amountCents > 0;
    }

    public long absoluteCents() {
        return Math.abs(amountCents);
    }
}
