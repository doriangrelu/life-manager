package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.CorrectExpense;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.CorrectExpenseCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ExpenseView;
import io.github.doriangrelu.lifemanager.budget.application.service.CorrectedExpenses;
import io.github.doriangrelu.lifemanager.budget.application.service.ExpenseAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.ExpenseRules;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.time.Clock;

/**
 * Corrige une dépense : mêmes règles qu'à la saisie, et rien ne change si la correction est refusée. Une dépense
 * importée qui change de catégorie met à jour la règle de son commerçant.
 */
@Singleton
class CorrectExpenseUseCase implements CorrectExpense {

    private final ExpenseAccess expenseAccess;
    private final ExpenseRules rules;
    private final CorrectedExpenses corrected;
    private final Clock clock;

    CorrectExpenseUseCase(ExpenseAccess expenseAccess, ExpenseRules rules, CorrectedExpenses corrected, Clock clock) {
        this.expenseAccess = expenseAccess;
        this.rules = rules;
        this.corrected = corrected;
        this.clock = clock;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public ExpenseView correct(CorrectExpenseCommand command) {
        var expense = expenseAccess.loadForMember(command.householdId(), command.expenseId(), command.requesterId());
        var before = expense.details().categoryId();
        var current = expense.details().projectId();
        expense.correct(rules.validDetails(expense.householdId(), command.input(), current), clock);
        // Dépense importée dont la catégorie change : la règle de son commerçant suit.
        corrected.save(expense, before);
        return ExpenseView.from(expense);
    }
}
