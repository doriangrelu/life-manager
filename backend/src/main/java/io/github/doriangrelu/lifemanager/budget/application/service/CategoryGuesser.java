package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Prépare le proposeur de catégories d'un foyer : règles apprises, modèle entraîné sur ses dépenses classées (toujours
 * à jour, il est refait à chaque demande) et connaissances de départ (familles du dictionnaire intégré reliées aux
 * catégories actives du foyer). À appeler dans une transaction.
 */
@Singleton
public class CategoryGuesser {

    private final BankImports imports;
    private final ClassificationData data;
    private final CategoryRepository categories;

    CategoryGuesser(BankImports imports, ClassificationData data, CategoryRepository categories) {
        this.imports = imports;
        this.data = data;
        this.categories = categories;
    }

    public HouseholdGuesser forHousehold(HouseholdId household) {
        return new HouseholdGuesser(imports.rules(household, CategoryKind.EXPENSE),
                CategoryModel.train(data.examples(household)), CategoryFamilies.categoriesFor(activeByName(household)));
    }

    /** Catégories de dépenses actives du foyer, par nom en minuscules. */
    public Map<String, UUID> activeByName(HouseholdId household) {
        var byName = new HashMap<String, UUID>();
        for (Category category : categories.findAllByHousehold(household, CategoryKind.EXPENSE)) {
            if (!category.archived()) {
                byName.put(category.name().value().toLowerCase(), category.id().value());
            }
        }
        return byName;
    }
}
