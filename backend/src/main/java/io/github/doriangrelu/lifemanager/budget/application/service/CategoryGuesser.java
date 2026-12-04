package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Prépare le proposeur de catégories d'un foyer : règles apprises, modèle entraîné sur ses dépenses classées (toujours
 * à jour, il est refait à chaque demande) et règles de départ. À appeler dans une transaction.
 */
@Singleton
public class CategoryGuesser {

    /** Règles de départ : mot cherché dans la clé du marchand → nom de catégorie par défaut. */
    public static final Map<String, String> SEED_WORDS = Map.ofEntries(
            Map.entry("intermarche", "Courses"), Map.entry("carrefour", "Courses"), Map.entry("lidl", "Courses"),
            Map.entry("leclerc", "Courses"), Map.entry("auchan", "Courses"), Map.entry("picard", "Courses"),
            Map.entry("franprix", "Courses"), Map.entry("monoprix", "Courses"), Map.entry("aldi", "Courses"),
            Map.entry("orange", "Abonnements"), Map.entry("spotify", "Abonnements"),
            Map.entry("netflix", "Abonnements"), Map.entry("deezer", "Abonnements"),
            Map.entry("bouygues", "Abonnements"), Map.entry("sfr", "Abonnements"),
            Map.entry("esso", "Transport"), Map.entry("totalenergies", "Transport"), Map.entry("autoroutes", "Transport"),
            Map.entry("pharmacie", "Santé"), Map.entry("restaurant", "Restaurants"), Map.entry("pizza", "Restaurants"),
            Map.entry("sushi", "Restaurants"), Map.entry("burger", "Restaurants"), Map.entry("brasserie", "Restaurants"));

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
                CategoryModel.train(data.examples(household)), seeds(household));
    }

    // Règles de départ, seulement vers les catégories actives du foyer qui portent le nom attendu.
    private Map<String, UUID> seeds(HouseholdId household) {
        var byName = new HashMap<String, UUID>();
        for (Category category : categories.findAllByHousehold(household, CategoryKind.EXPENSE)) {
            if (!category.archived()) {
                byName.put(category.name().value().toLowerCase(), category.id().value());
            }
        }
        var seeds = new HashMap<String, UUID>();
        SEED_WORDS.forEach((word, name) -> {
            var id = byName.get(name.toLowerCase());
            if (id != null) {
                seeds.put(word, id);
            }
        });
        return seeds;
    }
}
