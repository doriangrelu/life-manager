package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ClassifyMerchant;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.ExpenseReclassifier;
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
 * Classe les dépenses importées d'un commerçant restées en « Autre » : toutes passent dans la catégorie choisie, qui
 * devient la règle des imports suivants. Sans catégorie, le commerçant reste en « Autre » et ne revient plus.
 */
@Singleton
class ClassifyMerchantUseCase implements ClassifyMerchant {

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;
    private final CategoryRepository categories;
    private final ExpenseReclassifier reclassifier;
    private final BankImports imports;

    ClassifyMerchantUseCase(BudgetAccess access, UnclassifiedExpenses unclassified, CategoryRepository categories,
                            ExpenseReclassifier reclassifier, BankImports imports) {
        this.access = access;
        this.unclassified = unclassified;
        this.categories = categories;
        this.reclassifier = reclassifier;
        this.imports = imports;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public int classify(ClassifyMerchantCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var key = command.merchantKey();
        var target = command.categoryId() == null ? other(household) : chosen(household, command.categoryId());
        int done = 0;
        if (command.categoryId() != null) {
            var group = unclassified.group(household, key);
            done = group.map(g -> reclassifier.reclassify(household, g.expenseIds(), target.id())).orElse(0);
        }
        imports.learn(household, CategoryKind.EXPENSE, key, target.id().value());
        return done;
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
