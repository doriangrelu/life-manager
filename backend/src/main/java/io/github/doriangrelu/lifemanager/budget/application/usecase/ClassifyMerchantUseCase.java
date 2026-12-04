package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ClassifyMerchant;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.CategoryResolver;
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
    private final CategoryResolver resolver;

    ClassifyMerchantUseCase(BudgetAccess access, UnclassifiedExpenses unclassified, CategoryRepository categories,
                            MerchantClassifier classifier, CategoryResolver resolver) {
        this.access = access;
        this.unclassified = unclassified;
        this.categories = categories;
        this.classifier = classifier;
        this.resolver = resolver;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public int classify(ClassifyMerchantCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var target = target(household, command);
        var group = unclassified.group(household, command.merchantKey());
        if (group.isEmpty()) {
            classifier.learn(household, command.merchantKey(), target);
            return 0;
        }
        return classifier.classify(household, group.get(), target, command.moves());
    }

    // Nouvelle catégorie (créée, ou réutilisée si le nom existe), catégorie choisie, ou « Autre ».
    private CategoryId target(HouseholdId household, ClassifyMerchantCommand command) {
        if (command.categoryId() == null && command.moves()) {
            return resolver.resolve(household, CategoryKind.EXPENSE, null, command.newCategoryName());
        }
        return command.moves() ? chosen(household, command.categoryId()) : other(household);
    }

    private CategoryId other(HouseholdId household) {
        return unclassified.other(household).map(Category::id)
                .orElseThrow(() -> new InvalidValueException("Le foyer n'a pas de catégorie « Autre »"));
    }

    private CategoryId chosen(HouseholdId household, UUID categoryId) {
        return categories.findById(new CategoryId(categoryId))
                .filter(category -> category.isUsableFor(household, CategoryKind.EXPENSE))
                .map(Category::id)
                .orElseThrow(() -> new InvalidValueException("Choisissez une catégorie de dépenses du foyer"));
    }
}
