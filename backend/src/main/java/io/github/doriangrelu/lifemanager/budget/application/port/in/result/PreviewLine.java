package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Une opération du relevé avec la décision proposée.
 *
 * @param amountCents     montant signé : négatif = dépense, positif = rentrée
 * @param decision        IMPORT, IGNORE, MATCH (déjà dans le budget) ou CONFIRM (rentrée récurrente à confirmer)
 * @param reason          motif d'une ligne ignorée : INTERNAL_TRANSFER, SAVING ou WITHDRAWAL ; sinon {@code null}
 * @param newCategoryName catégorie à créer à l'import (« Remboursement »), ou {@code null}
 * @param match           dépense ou rentrée rapprochée (MATCH, CONFIRM), ou {@code null}
 * @param guess           catégorie proposée et niveau de confiance ({@link CategoryGuess#NONE} si rien)
 */
public record PreviewLine(String fingerprint, LocalDate date, long amountCents, String kind, String label,
                          String merchantKey, String decision, String reason, String newCategoryName,
                          ImportCandidate match, CategoryGuess guess) {

    /** Catégorie proposée, ou {@code null} (« À classer » ou {@code newCategoryName}). */
    public UUID categoryId() {
        return guess.categoryId();
    }
}
