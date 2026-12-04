package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportLineInput;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports.Settlement;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

import java.time.Clock;
import java.util.List;

/**
 * Tient le journal d'un import (à appeler dans sa transaction) : opérations réservées par empreinte, règles
 * apprises, dépenses « à vérifier » et bilan des propositions gardées.
 */
@Singleton
public class ImportJournal {

    private final BankImports imports;
    private final ClassificationData data;
    private final Clock clock;

    ImportJournal(BankImports imports, ClassificationData data, Clock clock) {
        this.imports = imports;
        this.data = data;
        this.clock = clock;
    }

    /** Réserve l'opération ; faux si elle l'était déjà (rien ne doit alors être créé). */
    public boolean claim(HouseholdId household, ImportLineInput line) {
        return imports.claim(household, line.fingerprint(), line.merchantKey(), line.date(), clock.instant());
    }

    /**
     * Enregistre l'issue de l'opération. La catégorie choisie devient la règle du marchand, sauf une proposition
     * « à vérifier » gardée sans y toucher : la dépense reste alors à confirmer dans le classement.
     */
    public void settle(HouseholdId household, ImportLineInput line, Settlement settlement) {
        imports.settle(household, line.fingerprint(), settlement);
        if (!"IMPORTED".equals(settlement.status()) || line.categoryId() == null) {
            return;
        }
        if (line.keptDoubtfulProposal()) {
            data.markToReview(household, line.fingerprint());
            return;
        }
        var kind = line.amountCents() > 0 ? CategoryKind.INCOME : CategoryKind.EXPENSE;
        imports.learn(household, kind, line.merchantKey(), line.categoryId());
        // Catégorie choisie à la main (pas de proposition, ou proposition changée) : l'exemple comptera double.
        if (kind == CategoryKind.EXPENSE && !line.keptProposal()) {
            data.markCorrected(household, line.fingerprint());
        }
    }

    /** Bilan des propositions faites pour les opérations réellement importées. */
    public void recordFeedback(HouseholdId household, List<ImportLineInput> imported) {
        int proposed = (int) imported.stream().filter(ImportLineInput::hadProposal).count();
        int accepted = (int) imported.stream().filter(ImportLineInput::keptProposal).count();
        if (proposed > 0) {
            data.recordFeedback(household, clock.instant(), proposed, accepted);
        }
    }
}
