package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ListUnclassified;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.UnclassifiedExpenses;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.UUID;

/** Liste les commerçants dont des dépenses importées sont restées en « Autre ». */
@Singleton
class ListUnclassifiedUseCase implements ListUnclassified {

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;

    ListUnclassifiedUseCase(BudgetAccess access, UnclassifiedExpenses unclassified) {
        this.access = access;
        this.unclassified = unclassified;
    }

    @Override
    @Transactional(transactionManager = "budget", readOnly = true)
    public List<UnclassifiedGroup> list(String requesterId, UUID householdId) {
        return unclassified.groups(access.householdOfMember(householdId, requesterId));
    }
}
