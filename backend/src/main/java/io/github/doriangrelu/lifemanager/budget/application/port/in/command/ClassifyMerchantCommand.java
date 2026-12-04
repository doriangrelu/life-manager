package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.UUID;

/**
 * Classement d'un commerçant : catégorie existante ({@code categoryId}), nouvelle catégorie ({@code newCategoryName}),
 * ou aucun des deux pour le laisser en « Autre ».
 */
public record ClassifyMerchantCommand(String requesterId, UUID householdId, String merchantKey, UUID categoryId,
                                      String newCategoryName) {

    /** Vrai si les dépenses doivent changer de catégorie (sinon : laisser en « Autre »). */
    public boolean moves() {
        return categoryId != null || (newCategoryName != null && !newCategoryName.isBlank());
    }
}
