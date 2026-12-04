package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;

import java.time.LocalDate;
import java.util.UUID;

/** Dépense créée par un import ; {@code merchantKey} est vide pour les imports d'avant la v0.18.0. */
@Introspected
public record ImportedExpenseRow(UUID expenseId, @Nullable String merchantKey, @Nullable String label,
                                 long amountCents, LocalDate day) {
}
