package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.CategorySuggestion;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies.Family;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryName;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Suggestions de catégories : une famille du dictionnaire intégré est suggérée dès que 2 commerçants ou
 * 3 opérations restées en « Autre » en relèvent.
 */
@Singleton
public class CategorySuggestions {

    private static final int MIN_MERCHANTS = 2;
    private static final int MIN_OPERATIONS = 3;
    private static final int SHOWN_MERCHANTS = 3;

    private final CategoryRepository categories;

    CategorySuggestions(CategoryRepository categories) {
        this.categories = categories;
    }

    public List<CategorySuggestion> of(HouseholdId household, List<UnclassifiedGroup> groups) {
        return CategoryFamilies.ALL.stream()
                .map(family -> suggestion(household, family, groupsOf(family, groups)))
                .filter(Objects::nonNull)
                .toList();
    }

    /** Groupes en « Autre » qui relèvent de cette famille. */
    public static List<UnclassifiedGroup> groupsOf(Family family, List<UnclassifiedGroup> groups) {
        return groups.stream()
                .filter(group -> !group.toReview())
                .filter(group -> CategoryFamilies.of(group.key()).filter(family::equals).isPresent())
                .toList();
    }

    private CategorySuggestion suggestion(HouseholdId household, Family family, List<UnclassifiedGroup> groups) {
        int count = groups.stream().mapToInt(UnclassifiedGroup::count).sum();
        if (groups.size() < MIN_MERCHANTS && count < MIN_OPERATIONS) {
            return null;
        }
        // Catégorie existante : la première des noms de la famille (« Logement » pour l'énergie, à défaut d'« Énergie »).
        var existing = family.categoryNames().stream()
                .map(name -> categories.findByName(household, CategoryKind.EXPENSE, new CategoryName(name)))
                .flatMap(Optional::stream)
                .filter(category -> !category.archived())
                .map(Category::id)
                .map(CategoryId::value)
                .findFirst()
                .orElse(null);
        var merchants = groups.stream().limit(SHOWN_MERCHANTS)
                .map(group -> group.label() == null ? group.key() : group.label()).toList();
        return new CategorySuggestion(family.name(), existing, count, merchants);
    }
}
