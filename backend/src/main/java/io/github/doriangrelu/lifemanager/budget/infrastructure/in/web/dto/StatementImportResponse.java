package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.serde.annotation.Serdeable;

/** Résultat d'un import : nombre de dépenses et rentrées créées. */
@Serdeable
public record StatementImportResponse(int created) {
}
