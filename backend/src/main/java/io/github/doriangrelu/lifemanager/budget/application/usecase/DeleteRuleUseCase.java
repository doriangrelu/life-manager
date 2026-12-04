package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.DeleteRule;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.RuleCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

/** Oublie la règle d'un commerçant : le modèle reprend la main au prochain import. */
@Singleton
class DeleteRuleUseCase implements DeleteRule {

    private final BudgetAccess access;
    private final ClassificationData data;

    DeleteRuleUseCase(BudgetAccess access, ClassificationData data) {
        this.access = access;
        this.data = data;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public void delete(RuleCommand command) {
        data.forgetRule(access.householdOfMember(command.householdId(), command.requesterId()), command.merchantKey());
    }
}
