package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;
import io.micronaut.core.annotation.Nullable;

import java.time.LocalDate;
import java.util.UUID;

/** Dépense ou rentrée non encore liée à une opération bancaire ; {@code type} = EXPENSE ou INCOME. */
@Introspected
public record ImportCandidateRow(String type, UUID id, long amountCents, LocalDate day, @Nullable String label,
                                 boolean recurring) {
}
