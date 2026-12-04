package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * État d'avant le dernier classement d'un commerçant, à remettre.
 *
 * @param previousRule catégorie de la règle d'avant, ou {@code null} s'il n'y en avait pas
 */
@Serdeable
public record UndoClassificationRequest(@NotNull @Size(max = 2000) List<UUID> expenseIds, @NotNull UUID categoryId,
                                        boolean toReview, @Nullable UUID previousRule) {
}
