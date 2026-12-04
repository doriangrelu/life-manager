package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportedExpense;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryName;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépenses importées restées en « Autre », regroupées par commerçant. Un commerçant « laissé en Autre » (règle vers
 * « Autre ») n'y figure plus. Clé du groupe : celle retenue à l'import, sinon celle du libellé (imports anciens).
 */
@Singleton
public class UnclassifiedExpenses {

    private static final CategoryName OTHER = new CategoryName("Autre");

    private final CategoryRepository categories;
    private final BankImports imports;

    UnclassifiedExpenses(CategoryRepository categories, BankImports imports) {
        this.categories = categories;
        this.imports = imports;
    }

    /** Catégorie de dépenses « Autre » du foyer, si elle existe. */
    public Optional<Category> other(HouseholdId household) {
        return categories.findByName(household, CategoryKind.EXPENSE, OTHER);
    }

    /** Groupes à classer, du commerçant le plus fréquent au moins fréquent. */
    public List<UnclassifiedGroup> groups(HouseholdId household) {
        return other(household).map(other -> groupsIn(household, other.id().value())).orElse(List.of());
    }

    /** Le groupe de ce commerçant, s'il reste des dépenses à classer. */
    public Optional<UnclassifiedGroup> group(HouseholdId household, String key) {
        return groups(household).stream().filter(group -> group.key().equals(key)).findFirst();
    }

    private List<UnclassifiedGroup> groupsIn(HouseholdId household, UUID otherId) {
        var rules = imports.rules(household, CategoryKind.EXPENSE);
        var byKey = new LinkedHashMap<String, List<ImportedExpense>>();
        for (var expense : imports.importedExpenses(household, otherId)) {
            var key = keyOf(expense);
            if (!key.isEmpty() && !otherId.equals(rules.get(key))) {
                byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(expense);
            }
        }
        return byKey.entrySet().stream().map(UnclassifiedExpenses::toGroup)
                .sorted(Comparator.comparingInt(UnclassifiedGroup::count).reversed()
                        .thenComparing(UnclassifiedGroup::totalCents, Comparator.reverseOrder()))
                .toList();
    }

    private static String keyOf(ImportedExpense expense) {
        if (expense.merchantKey() != null && !expense.merchantKey().isBlank()) {
            return expense.merchantKey();
        }
        return expense.label() == null ? "" : BankLabels.key(expense.label());
    }

    // Les dépenses arrivent de la plus récente à la plus ancienne : la première donne le libellé et la date.
    private static UnclassifiedGroup toGroup(Map.Entry<String, List<ImportedExpense>> entry) {
        var expenses = entry.getValue();
        var latest = expenses.getFirst();
        long total = expenses.stream().mapToLong(ImportedExpense::amountCents).sum();
        return new UnclassifiedGroup(entry.getKey(), latest.label(), total, latest.day(),
                expenses.stream().map(ImportedExpense::expenseId).toList());
    }
}
