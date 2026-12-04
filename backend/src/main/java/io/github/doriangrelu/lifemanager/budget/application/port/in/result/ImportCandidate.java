package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Dépense ou rentrée déjà dans le budget, candidate au rapprochement avec une opération du relevé.
 *
 * @param type      EXPENSE ou INCOME
 * @param recurring vrai si elle vient d'une échéance récurrente (rentrée : association à confirmer)
 */
public record ImportCandidate(String type, UUID id, long amountCents, LocalDate day, String label,
                              boolean recurring) {
}
