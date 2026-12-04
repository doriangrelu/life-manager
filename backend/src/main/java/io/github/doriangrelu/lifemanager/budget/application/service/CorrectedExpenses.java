package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ExpenseRepository;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Expense;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.kernel.application.port.out.DomainEventPublisher;
import jakarta.inject.Singleton;

import java.util.List;

/**
 * Enregistre une dépense corrigée (à appeler dans une transaction). Si sa catégorie a changé et qu'elle vient d'un
 * relevé, le choix devient la règle de son commerçant, elle n'est plus « à vérifier » et compte double pour le modèle.
 */
@Singleton
public class CorrectedExpenses {

    private final ExpenseRepository expenses;
    private final DomainEventPublisher events;
    private final ClassificationData data;
    private final MerchantClassifier classifier;

    CorrectedExpenses(ExpenseRepository expenses, DomainEventPublisher events, ClassificationData data,
                      MerchantClassifier classifier) {
        this.expenses = expenses;
        this.events = events;
        this.data = data;
        this.classifier = classifier;
    }

    /** @param before catégorie avant la correction */
    public void save(Expense expense, CategoryId before) {
        expenses.save(expense);
        events.publishEventsOf(expense);
        var after = expense.details().categoryId();
        if (after.equals(before)) {
            return;
        }
        var household = expense.householdId();
        var ids = List.of(expense.id().value());
        data.merchantKeyOf(household, expense.id().value()).ifPresent(key -> {
            classifier.learn(household, key, after);
            data.clearReview(household, ids);
            data.markCorrected(household, ids, true);
        });
    }
}
