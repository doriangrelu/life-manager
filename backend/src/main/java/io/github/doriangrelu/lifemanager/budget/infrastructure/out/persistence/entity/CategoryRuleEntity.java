package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.entity;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;

import java.util.UUID;

/** Ligne de la table {@code budget.category_rule} : catégorie apprise pour un marchand. */
@MappedEntity("category_rule")
public record CategoryRuleEntity(@Id UUID householdId, String kind, String merchantKey, UUID categoryId) {
}
