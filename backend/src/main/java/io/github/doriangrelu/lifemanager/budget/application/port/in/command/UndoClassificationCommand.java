package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.List;
import java.util.UUID;

/**
 * Annulation du dernier classement d'un commerçant : état d'avant à remettre.
 *
 * @param expenseIds   dépenses du groupe classé
 * @param categoryId   leur catégorie d'avant
 * @param toReview     vrai si elles étaient « à vérifier »
 * @param previousRule catégorie de la règle d'avant, ou {@code null} s'il n'y en avait pas
 */
public record UndoClassificationCommand(String requesterId, UUID householdId, String merchantKey,
                                        List<UUID> expenseIds, UUID categoryId, boolean toReview,
                                        UUID previousRule) {

    public UndoClassificationCommand {
        expenseIds = List.copyOf(expenseIds);
    }
}
