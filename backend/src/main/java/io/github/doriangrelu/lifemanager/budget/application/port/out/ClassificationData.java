package io.github.doriangrelu.lifemanager.budget.application.port.out;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportFeedback;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Données du classement : exemples du modèle, dépenses à classer, marques « à vérifier », bilans d'import. */
public interface ClassificationData {

    /** Dépenses avec libellé classées dans une catégorie de dépenses active autre que « Autre », les plus récentes d'abord. */
    List<CategoryModel.Example> examples(HouseholdId household);

    /**
     * Dépenses à classer, la plus récente d'abord : en « Autre » avec un libellé, ou importées « à vérifier ».
     *
     * @param otherId catégorie « Autre » du foyer, ou {@code null} s'il n'en a pas
     */
    List<ToClassify> toClassify(HouseholdId household, UUID otherId);

    /** Marque « à vérifier » la dépense créée par cette opération du relevé. */
    void markToReview(HouseholdId household, String fingerprint);

    /** Retire la marque « à vérifier » de ces dépenses. */
    void clearReview(HouseholdId household, Collection<UUID> expenseIds);

    /** Remet la marque « à vérifier » sur ces dépenses (annulation d'un classement). */
    void markToReview(HouseholdId household, Collection<UUID> expenseIds);

    /** Dépenses dont la catégorie a été choisie ou corrigée à la main (vrai) ou plus (faux). */
    void markCorrected(HouseholdId household, Collection<UUID> expenseIds, boolean corrected);

    /** Dépense créée par cette opération du relevé, dont la catégorie a été choisie à la main. */
    void markCorrected(HouseholdId household, String fingerprint);

    /** Clé du marchand d'une dépense importée. */
    Optional<String> merchantKeyOf(HouseholdId household, UUID expenseId);

    void recordFeedback(HouseholdId household, Instant at, int proposed, int accepted);

    /** Bilans des derniers imports, le plus récent d'abord. */
    List<ImportFeedback> recentFeedback(HouseholdId household, int limit);

    /** Oublie la règle de dépenses de ce commerçant. */
    void forgetRule(HouseholdId household, String merchantKey);

    /**
     * Dépense à classer.
     *
     * @param merchantKey clé du marchand retenue à l'import, ou {@code null} (saisie à la main, import ancien)
     * @param toReview    importée avec une proposition « à vérifier »
     */
    record ToClassify(UUID expenseId, String merchantKey, String label, long amountCents, LocalDate day,
                      UUID categoryId, boolean toReview) {
    }
}
