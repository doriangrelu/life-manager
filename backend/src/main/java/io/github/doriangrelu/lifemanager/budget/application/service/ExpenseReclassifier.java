package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.out.ExpenseRepository;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.ExpenseDetails;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.ExpenseId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.kernel.application.port.out.DomainEventPublisher;
import jakarta.inject.Singleton;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Change la catégorie de dépenses du foyer, sans toucher au reste (à appeler dans une transaction). */
@Singleton
public class ExpenseReclassifier {

    private final ExpenseRepository expenses;
    private final DomainEventPublisher events;
    private final Clock clock;

    ExpenseReclassifier(ExpenseRepository expenses, DomainEventPublisher events, Clock clock) {
        this.expenses = expenses;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Renvoie le nombre de dépenses reclassées (une dépense d'un autre foyer, supprimée ou déjà dans la catégorie
     * est ignorée).
     */
    public int reclassify(HouseholdId household, List<UUID> expenseIds, CategoryId target) {
        int done = 0;
        for (var id : expenseIds) {
            var found = expenses.findById(new ExpenseId(id))
                    .filter(expense -> expense.belongsTo(household) && !expense.details().categoryId().equals(target));
            if (found.isPresent()) {
                var expense = found.get();
                var d = expense.details();
                expense.correct(new ExpenseDetails(d.amount(), target, d.spentOn(), d.paidBy(), d.beneficiary(),
                        d.label(), d.projectId()), clock);
                expenses.save(expense);
                events.publishEventsOf(expense);
                done++;
            }
        }
        return done;
    }
}
