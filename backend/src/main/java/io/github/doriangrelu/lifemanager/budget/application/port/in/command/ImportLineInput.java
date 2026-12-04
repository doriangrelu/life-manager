package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Une opération du relevé et la décision du membre.
 *
 * @param amountCents        montant signé : négatif = dépense, positif = rentrée
 * @param decision           IMPORT (créer), IGNORE, MATCH (relier à {@code matchId}) ou LINK_RECURRING (la rentrée
 *                           arrive par l'échéance récurrente que la PWA vient de confirmer)
 * @param categoryId         catégorie choisie (IMPORT), ou {@code null} avec {@code newCategoryName}
 * @param matchId            dépense ou rentrée existante (MATCH), sinon {@code null}
 * @param proposedCategoryId catégorie que l'appli proposait, ou {@code null}
 * @param confidence         niveau de cette proposition (SURE, LIKELY, CHECK, NONE), ou {@code null}
 */
public record ImportLineInput(String fingerprint, LocalDate date, long amountCents, String label,
                              String merchantKey, String decision, UUID categoryId, String newCategoryName,
                              UUID matchId, UUID proposedCategoryId, String confidence) {

    /** Vrai pour une dépense à créer pour laquelle l'appli proposait une catégorie. */
    public boolean hadProposal() {
        return "IMPORT".equals(decision) && amountCents < 0 && proposedCategoryId != null;
    }

    /** Vrai si la proposition a été gardée telle quelle. */
    public boolean keptProposal() {
        return hadProposal() && proposedCategoryId.equals(categoryId);
    }

    /** Proposition « à vérifier » gardée sans y toucher : la dépense restera à confirmer. */
    public boolean keptDoubtfulProposal() {
        return keptProposal() && "CHECK".equals(confidence);
    }
}
