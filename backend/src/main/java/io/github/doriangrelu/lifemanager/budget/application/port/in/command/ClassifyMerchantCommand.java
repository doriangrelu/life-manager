package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.UUID;

/**
 * Choix d'une catégorie pour un commerçant.
 *
 * @param requesterId {@code sub} Keycloak du demandeur
 * @param merchantKey clé du commerçant (voir les groupes à classer)
 * @param categoryId  nouvelle catégorie de dépenses, ou {@code null} pour laisser le commerçant en « Autre »
 */
public record ClassifyMerchantCommand(String requesterId, UUID householdId, String merchantKey, UUID categoryId) {
}
