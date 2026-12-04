package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;

import java.util.UUID;

/** Dépense classée qui sert d'exemple au modèle ; {@code corrected} : catégorie choisie ou corrigée à la main. */
@Introspected
public record ExampleRow(String label, UUID categoryId, long amountCents, boolean corrected) {
}
