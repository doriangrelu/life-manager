package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData.ToClassify;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryName;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.MonthlyPattern;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépenses à classer, regroupées par commerçant : en « Autre » avec un libellé (importées ou saisies), ou importées
 * avec une proposition à vérifier. Un commerçant « laissé en Autre » (règle vers « Autre ») n'y figure plus.
 * Clé du groupe : celle retenue à l'import, sinon celle du libellé.
 */
@Singleton
public class UnclassifiedExpenses {

    private static final CategoryName OTHER = new CategoryName("Autre");

    private final CategoryRepository categories;
    private final BankImports imports;
    private final ClassificationData data;

    UnclassifiedExpenses(CategoryRepository categories, BankImports imports, ClassificationData data) {
        this.categories = categories;
        this.imports = imports;
        this.data = data;
    }

    /** Catégorie de dépenses « Autre » du foyer, si elle existe. */
    public Optional<Category> other(HouseholdId household) {
        return categories.findByName(household, CategoryKind.EXPENSE, OTHER);
    }

    /** Groupes à classer, du commerçant le plus fréquent au moins fréquent. */
    public List<UnclassifiedGroup> groups(HouseholdId household) {
        var otherId = other(household).map(other -> other.id().value()).orElse(null);
        var rules = imports.rules(household, CategoryKind.EXPENSE);
        var byKey = new LinkedHashMap<String, List<ToClassify>>();
        for (var expense : data.toClassify(household, otherId)) {
            var key = keyOf(expense);
            var keptInOther = !expense.toReview() && otherId != null && otherId.equals(rules.get(key));
            if (!key.isEmpty() && !keptInOther) {
                byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(expense);
            }
        }
        return byKey.entrySet().stream().map(entry -> toGroup(entry, otherId))
                .sorted(Comparator.comparingInt(UnclassifiedGroup::count).reversed()
                        .thenComparing(UnclassifiedGroup::totalCents, Comparator.reverseOrder()))
                .toList();
    }

    /** Le groupe de ce commerçant, s'il reste des dépenses à classer. */
    public Optional<UnclassifiedGroup> group(HouseholdId household, String key) {
        return groups(household).stream().filter(group -> group.key().equals(key)).findFirst();
    }

    /** Nombre de dépenses à classer. */
    public int count(HouseholdId household) {
        return groups(household).stream().mapToInt(UnclassifiedGroup::count).sum();
    }

    private static String keyOf(ToClassify expense) {
        if (expense.merchantKey() != null && !expense.merchantKey().isBlank()) {
            return expense.merchantKey();
        }
        return expense.label() == null ? "" : BankLabels.key(expense.label());
    }

    // Les dépenses arrivent de la plus récente à la plus ancienne : la première donne le libellé et la date.
    private static UnclassifiedGroup toGroup(Map.Entry<String, List<ToClassify>> entry, UUID otherId) {
        var expenses = entry.getValue();
        var latest = expenses.getFirst();
        long total = expenses.stream().mapToLong(ToClassify::amountCents).sum();
        var toReview = expenses.stream().noneMatch(expense -> expense.categoryId().equals(otherId));
        var monthly = MonthlyPattern.isMonthly(expenses.stream()
                .map(expense -> Map.entry(expense.day(), expense.amountCents())).toList());
        return new UnclassifiedGroup(entry.getKey(), latest.label(), total, latest.day(),
                expenses.stream().map(ToClassify::expenseId).toList(), toReview, latest.categoryId(), monthly);
    }
}
