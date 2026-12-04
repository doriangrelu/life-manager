package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.CountToClassify;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.UnclassifiedExpenses;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.UUID;

/** Compte les dépenses à classer d'un foyer. */
@Singleton
class CountToClassifyUseCase implements CountToClassify {

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;

    CountToClassifyUseCase(BudgetAccess access, UnclassifiedExpenses unclassified) {
        this.access = access;
        this.unclassified = unclassified;
    }

    @Override
    @Transactional(transactionManager = "budget", readOnly = true)
    public int count(String requesterId, UUID householdId) {
        return unclassified.count(access.householdOfMember(householdId, requesterId));
    }
}
