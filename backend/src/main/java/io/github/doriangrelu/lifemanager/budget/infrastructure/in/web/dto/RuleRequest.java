package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Nouvelle catégorie d'une règle apprise. */
@Serdeable
public record RuleRequest(@NotNull UUID categoryId) {
}
