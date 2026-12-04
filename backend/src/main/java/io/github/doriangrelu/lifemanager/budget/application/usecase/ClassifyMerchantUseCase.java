package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ClassifyMerchant;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.MerchantClassifier;
import io.github.doriangrelu.lifemanager.budget.application.service.UnclassifiedExpenses;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.UUID;

/**
 * Classe les dépenses à classer d'un commerçant (en « Autre » ou à vérifier) : toutes passent dans la catégorie
 * choisie, qui devient la règle des imports suivants. Sans catégorie, le commerçant reste en « Autre » et ne revient
 * plus.
 */
@Singleton
class ClassifyMerchantUseCase implements ClassifyMerchant {

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;
    private final CategoryRepository categories;
    private final MerchantClassifier classifier;

    ClassifyMerchantUseCase(BudgetAccess access, UnclassifiedExpenses unclassified, CategoryRepository categories,
                            MerchantClassifier classifier) {
        this.access = access;
        this.unclassified = unclassified;
        this.categories = categories;
        this.classifier = classifier;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public int classify(ClassifyMerchantCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var move = command.categoryId() != null;
        var target = move ? chosen(household, command.categoryId()) : other(household);
        var group = unclassified.group(household, command.merchantKey());
        if (group.isEmpty()) {
            classifier.learn(household, command.merchantKey(), target.id());
            return 0;
        }
        return classifier.classify(household, group.get(), target.id(), move);
    }

    private Category other(HouseholdId household) {
        return unclassified.other(household)
                .orElseThrow(() -> new InvalidValueException("Le foyer n'a pas de catégorie « Autre »"));
    }

    private Category chosen(HouseholdId household, UUID categoryId) {
        return categories.findById(new CategoryId(categoryId))
                .filter(category -> category.isUsableFor(household, CategoryKind.EXPENSE))
                .orElseThrow(() -> new InvalidValueException("Choisissez une catégorie de dépenses du foyer"));
    }
}
