package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.repository;

import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.entity.CategoryRuleEntity;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection.ExampleRow;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection.FeedbackRow;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection.ToClassifyRow;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.GenericRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Accès SQL du classement (datasource du domaine budget). */
@Repository("budget")
@JdbcRepository(dialect = Dialect.POSTGRES)
public interface ClassificationJdbcRepository extends GenericRepository<CategoryRuleEntity, UUID> {

    /** Au plus 5 000 exemples : assez pour apprendre, et le modèle reste instantané. */
    @Query("""
            SELECT e.label, e.category_id, e.amount_cents, COALESCE(b.corrected, FALSE) AS corrected
            FROM expense e JOIN category c ON c.id = e.category_id
              LEFT JOIN bank_operation b ON b.expense_id = e.id AND b.household_id = e.household_id
            WHERE e.household_id = :householdId AND e.label IS NOT NULL AND NOT c.archived
              AND c.kind = 'EXPENSE' AND lower(c.name) <> 'autre'
            ORDER BY e.spent_on DESC
            LIMIT 5000""")
    List<ExampleRow> findExamples(UUID householdId);

    @Query("""
            SELECT e.id AS expense_id, b.merchant_key, e.label, e.amount_cents, e.spent_on AS day, e.category_id,
                   COALESCE(b.to_review, FALSE) AS to_review
            FROM expense e LEFT JOIN bank_operation b ON b.expense_id = e.id AND b.household_id = e.household_id
            WHERE e.household_id = :householdId
              AND ((e.category_id = :otherId AND e.label IS NOT NULL) OR b.to_review)
            ORDER BY e.spent_on DESC""")
    List<ToClassifyRow> findToClassify(UUID householdId, @Nullable UUID otherId);

    @Query("UPDATE bank_operation SET to_review = TRUE WHERE household_id = :householdId AND fingerprint = :fingerprint")
    void markToReview(UUID householdId, String fingerprint);

    @Query("""
            UPDATE bank_operation SET to_review = FALSE
            WHERE household_id = :householdId AND expense_id IN (:expenseIds)""")
    void clearReview(UUID householdId, Collection<UUID> expenseIds);

    @Query("""
            UPDATE bank_operation SET to_review = TRUE
            WHERE household_id = :householdId AND expense_id IN (:expenseIds)""")
    void markExpensesToReview(UUID householdId, Collection<UUID> expenseIds);

    @Query("""
            UPDATE bank_operation SET corrected = :corrected
            WHERE household_id = :householdId AND expense_id IN (:expenseIds)""")
    void setCorrected(UUID householdId, Collection<UUID> expenseIds, boolean corrected);

    @Query("UPDATE bank_operation SET corrected = TRUE WHERE household_id = :householdId AND fingerprint = :fingerprint")
    void markCorrected(UUID householdId, String fingerprint);

    @Query("""
            SELECT merchant_key FROM bank_operation
            WHERE household_id = :householdId AND expense_id = :expenseId AND merchant_key IS NOT NULL""")
    List<String> findMerchantKey(UUID householdId, UUID expenseId);

    @Query("""
            INSERT INTO import_feedback (id, household_id, imported_at, proposed, accepted)
            VALUES (:id, :householdId, :importedAt, :proposed, :accepted)""")
    void insertFeedback(UUID id, UUID householdId, Instant importedAt, int proposed, int accepted);

    @Query("""
            SELECT imported_at, proposed, accepted FROM import_feedback
            WHERE household_id = :householdId ORDER BY imported_at DESC LIMIT :limit""")
    List<FeedbackRow> findFeedback(UUID householdId, int limit);

    @Query("DELETE FROM category_rule WHERE household_id = :householdId AND kind = 'EXPENSE' AND merchant_key = :key")
    void deleteRule(UUID householdId, String key);
}
