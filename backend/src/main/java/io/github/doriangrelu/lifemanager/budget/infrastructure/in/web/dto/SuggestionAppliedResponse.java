package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.serde.annotation.Serdeable;

import java.util.UUID;

/** Suggestion acceptée : catégorie utilisée et nombre de dépenses rangées dedans. */
@Serdeable
public record SuggestionAppliedResponse(UUID categoryId, int classified) {
}
