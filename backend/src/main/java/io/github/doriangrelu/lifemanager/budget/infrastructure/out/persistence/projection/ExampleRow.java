package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;

import java.util.UUID;

/** Dépense classée qui sert d'exemple au modèle. */
@Introspected
public record ExampleRow(String label, UUID categoryId) {
}
