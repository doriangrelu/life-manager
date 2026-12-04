package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Dépenses à classer d'un même commerçant : restées en « Autre », ou importées avec une proposition à vérifier.
 *
 * @param key        clé du marchand (sert à les classer)
 * @param label      libellé de la plus récente, ou {@code null}
 * @param totalCents total des dépenses, en centimes
 * @param lastDay    jour de la plus récente
 * @param expenseIds dépenses du groupe
 * @param toReview   vrai si aucune n'est en « Autre » : il s'agit de confirmer la catégorie actuelle
 * @param categoryId catégorie actuelle de la plus récente
 * @param monthly    revient chaque mois avec un montant proche (abonnement, loyer…)
 */
public record UnclassifiedGroup(String key, String label, long totalCents, LocalDate lastDay, List<UUID> expenseIds,
                                boolean toReview, UUID categoryId, boolean monthly) {

    public UnclassifiedGroup {
        expenseIds = List.copyOf(expenseIds);
    }

    public int count() {
        return expenseIds.size();
    }

    /** Montant moyen d'une dépense du groupe, en centimes. */
    public long averageCents() {
        return expenseIds.isEmpty() ? 0 : totalCents / expenseIds.size();
    }
}
