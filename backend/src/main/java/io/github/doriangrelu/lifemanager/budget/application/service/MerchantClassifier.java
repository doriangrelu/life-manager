package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import jakarta.inject.Singleton;

/**
 * Classe un commerçant (à appeler dans une transaction) : ses dépenses à classer passent dans la catégorie choisie,
 * ne sont plus « à vérifier », et le choix devient la règle des imports suivants.
 */
@Singleton
public class MerchantClassifier {

    private final ExpenseReclassifier reclassifier;
    private final ClassificationData data;
    private final BankImports imports;

    MerchantClassifier(ExpenseReclassifier reclassifier, ClassificationData data, BankImports imports) {
        this.reclassifier = reclassifier;
        this.data = data;
        this.imports = imports;
    }

    /**
     * @param move faux pour « laisser en Autre » : rien ne bouge, seule la règle est retenue
     * @return nombre de dépenses qui ont changé de catégorie
     */
    public int classify(HouseholdId household, UnclassifiedGroup group, CategoryId target, boolean move) {
        int moved = move ? reclassifier.reclassify(household, group.expenseIds(), target) : 0;
        data.clearReview(household, group.expenseIds());
        // Choix fait à la main : ces dépenses compteront double dans l'apprentissage.
        data.markCorrected(household, group.expenseIds(), true);
        learn(household, group.key(), target);
        return moved;
    }

    /** Retient seulement la règle (commerçant sans dépense à classer). */
    public void learn(HouseholdId household, String key, CategoryId target) {
        imports.learn(household, CategoryKind.EXPENSE, key, target.value());
    }
}
