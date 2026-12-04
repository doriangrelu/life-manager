package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;

import java.time.LocalDate;
import java.util.UUID;

/** Dépense à classer : en « Autre » avec un libellé, ou importée « à vérifier ». */
@Introspected
public record ToClassifyRow(UUID expenseId, @Nullable String merchantKey, @Nullable String label, long amountCents,
                            LocalDate day, UUID categoryId, boolean toReview) {
}
