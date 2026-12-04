package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Une opération du relevé et la décision du membre.
 *
 * @param amountCents     montant signé : négatif = dépense, positif = rentrée
 * @param decision        IMPORT (créer), IGNORE, MATCH (relier à {@code matchId}) ou LINK_RECURRING (la rentrée
 *                        arrive par l'échéance récurrente que la PWA vient de confirmer)
 * @param categoryId      catégorie choisie (IMPORT), ou {@code null} avec {@code newCategoryName}
 * @param matchId         dépense ou rentrée existante (MATCH), sinon {@code null}
 */
public record ImportLineInput(String fingerprint, LocalDate date, long amountCents, String label,
                              String merchantKey, String decision, UUID categoryId, String newCategoryName,
                              UUID matchId) {
}
