package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Dépense créée par un import de relevé.
 *
 * @param merchantKey clé du marchand retenue à l'import, ou {@code null} (imports d'avant la v0.18.0)
 * @param label       libellé de la dépense, ou {@code null}
 */
public record ImportedExpense(UUID expenseId, String merchantKey, String label, long amountCents, LocalDate day) {
}
