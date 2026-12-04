package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportFeedback;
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

    private static final int RECENT_IMPORTS = 3;
    private static final int MIN_PROPOSED = 20;
    private static final int KEPT_PERCENT = 70;
    private static final int HUNDRED = 100;
    private static final String OTHER = "autre";

    private final BankImports imports;
    private final ClassificationData data;
    private final CategoryRepository categories;

    CategoryGuesser(BankImports imports, ClassificationData data, CategoryRepository categories) {
        this.imports = imports;
        this.data = data;
        this.categories = categories;
    }

    public HouseholdGuesser forHousehold(HouseholdId household) {
        var active = activeByName(household);
        var withoutOther = active.entrySet().stream().filter(entry -> !OTHER.equals(entry.getKey()))
                .sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).toList();
        return new HouseholdGuesser(imports.rules(household, CategoryKind.EXPENSE),
                CategoryModel.train(data.examples(household), mostlyChanged(household)),
                CategoryFamilies.categoriesFor(active), withoutOther);
    }

    // Prudence : moins de 70 % des propositions gardées sur les derniers imports (au moins 20 propositions).
    private boolean mostlyChanged(HouseholdId household) {
        var recent = data.recentFeedback(household, RECENT_IMPORTS);
        int proposed = recent.stream().mapToInt(ImportFeedback::proposed).sum();
        int accepted = recent.stream().mapToInt(ImportFeedback::accepted).sum();
        return proposed >= MIN_PROPOSED && accepted * HUNDRED < proposed * KEPT_PERCENT;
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
