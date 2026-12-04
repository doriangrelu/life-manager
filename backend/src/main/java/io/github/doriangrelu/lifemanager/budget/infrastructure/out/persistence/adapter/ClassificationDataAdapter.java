package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.adapter;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportFeedback;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.repository.ClassificationJdbcRepository;
import jakarta.inject.Singleton;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Implémente les données du classement avec PostgreSQL (expense, bank_operation, import_feedback, category_rule). */
@Singleton
class ClassificationDataAdapter implements ClassificationData {

    private final ClassificationJdbcRepository table;

    ClassificationDataAdapter(ClassificationJdbcRepository table) {
        this.table = table;
    }

    @Override
    public List<CategoryModel.Example> examples(HouseholdId household) {
        return table.findExamples(household.value()).stream()
                .map(row -> new CategoryModel.Example(row.label(), row.categoryId(), row.amountCents(),
                        row.corrected()))
                .toList();
    }

    @Override
    public List<ToClassify> toClassify(HouseholdId household, UUID otherId) {
        return table.findToClassify(household.value(), otherId).stream()
                .map(row -> new ToClassify(row.expenseId(), row.merchantKey(), row.label(), row.amountCents(),
                        row.day(), row.categoryId(), row.toReview()))
                .toList();
    }

    @Override
    public void markToReview(HouseholdId household, String fingerprint) {
        table.markToReview(household.value(), fingerprint);
    }

    @Override
    public void clearReview(HouseholdId household, Collection<UUID> expenseIds) {
        if (!expenseIds.isEmpty()) {
            table.clearReview(household.value(), expenseIds);
        }
    }

    @Override
    public void markToReview(HouseholdId household, Collection<UUID> expenseIds) {
        if (!expenseIds.isEmpty()) {
            table.markExpensesToReview(household.value(), expenseIds);
        }
    }

    @Override
    public void markCorrected(HouseholdId household, Collection<UUID> expenseIds, boolean corrected) {
        if (!expenseIds.isEmpty()) {
            table.setCorrected(household.value(), expenseIds, corrected);
        }
    }

    @Override
    public void markCorrected(HouseholdId household, String fingerprint) {
        table.markCorrected(household.value(), fingerprint);
    }

    @Override
    public Optional<String> merchantKeyOf(HouseholdId household, UUID expenseId) {
        return table.findMerchantKey(household.value(), expenseId).stream().filter(key -> !key.isBlank()).findFirst();
    }

    @Override
    public void recordFeedback(HouseholdId household, Instant at, int proposed, int accepted) {
        table.insertFeedback(UUID.randomUUID(), household.value(), at, proposed, accepted);
    }

    @Override
    public List<ImportFeedback> recentFeedback(HouseholdId household, int limit) {
        return table.findFeedback(household.value(), limit).stream()
                .map(row -> new ImportFeedback(row.importedAt(), row.proposed(), row.accepted())).toList();
    }

    @Override
    public void forgetRule(HouseholdId household, String merchantKey) {
        table.deleteRule(household.value(), merchantKey);
    }
}
