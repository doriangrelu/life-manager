package io.github.doriangrelu.lifemanager.budget.application.port.out;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportedExpense;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Mémoire des imports de relevés : opérations déjà vues, règles de catégorie, dépenses et rentrées à rapprocher. */
public interface BankImports {

    /** Parmi ces empreintes, celles déjà enregistrées pour le foyer. */
    Set<String> knownFingerprints(HouseholdId household, Collection<String> fingerprints);

    /**
     * Enregistre l'opération si elle ne l'est pas encore.
     *
     * @param merchantKey clé du marchand (regroupement des opérations à classer), ou {@code null}
     * @return faux si elle l'était déjà (double envoi) : rien n'est alors créé
     */
    boolean claim(HouseholdId household, String fingerprint, String merchantKey, LocalDate operatedOn, Instant at);

    /** Dépenses créées par un import et encore classées dans cette catégorie, la plus récente d'abord. */
    List<ImportedExpense> importedExpenses(HouseholdId household, UUID categoryId);

    /** Statut final et éléments liés d'une opération réservée par {@link #claim}. */
    void settle(HouseholdId household, String fingerprint, Settlement settlement);

    /** Dépenses et rentrées de la période qui ne sont encore liées à aucune opération bancaire. */
    List<ImportCandidate> unlinkedCandidates(HouseholdId household, LocalDate from, LocalDate to);

    /** Catégorie apprise par clé de marchand. */
    Map<String, UUID> rules(HouseholdId household, CategoryKind kind);

    void learn(HouseholdId household, CategoryKind kind, String merchantKey, UUID categoryId);

    /**
     * Issue d'une opération.
     *
     * @param status    IMPORTED, IGNORED ou MATCHED
     * @param expenseId dépense liée, ou {@code null}
     * @param incomeId  rentrée liée, ou {@code null}
     */
    record Settlement(String status, UUID expenseId, UUID incomeId) {
    }
}
