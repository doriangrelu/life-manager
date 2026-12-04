package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.repository;

import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.entity.CategoryRuleEntity;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection.ImportCandidateRow;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection.ImportedExpenseRow;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.annotation.Repository;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.GenericRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Accès SQL aux imports de relevés (datasource du domaine budget). */
@Repository("budget")
@JdbcRepository(dialect = Dialect.POSTGRES)
public interface BankImportJdbcRepository extends GenericRepository<CategoryRuleEntity, UUID> {

    @Query("SELECT fingerprint FROM bank_operation WHERE household_id = :householdId AND fingerprint IN (:fingerprints)")
    List<String> findKnown(UUID householdId, Collection<String> fingerprints);

    /** Réserve l'opération ; 0 si elle l'était déjà (sans erreur, la transaction reste utilisable). */
    @Query("""
            INSERT INTO bank_operation (household_id, fingerprint, merchant_key, status, operated_on, recorded_at)
            VALUES (:householdId, :fingerprint, :merchantKey, 'IGNORED', :operatedOn, :recordedAt)
            ON CONFLICT (household_id, fingerprint) DO NOTHING""")
    long insertIfAbsent(UUID householdId, String fingerprint, @Nullable String merchantKey, LocalDate operatedOn,
                        Instant recordedAt);

    /** Dépenses importées (opération au statut IMPORTED) encore classées dans la catégorie donnée. */
    @Query("""
            SELECT e.id AS expense_id, b.merchant_key, e.label, e.amount_cents, e.spent_on AS day
            FROM bank_operation b JOIN expense e ON e.id = b.expense_id
            WHERE b.household_id = :householdId AND b.status = 'IMPORTED' AND e.household_id = :householdId
              AND e.category_id = :categoryId
            ORDER BY e.spent_on DESC""")
    List<ImportedExpenseRow> findImportedExpenses(UUID householdId, UUID categoryId);

    @Query("""
            UPDATE bank_operation SET status = :status, expense_id = :expenseId, income_id = :incomeId
            WHERE household_id = :householdId AND fingerprint = :fingerprint""")
    void settle(UUID householdId, String fingerprint, String status, @Nullable UUID expenseId,
                @Nullable UUID incomeId);

    @Query("""
            SELECT 'EXPENSE' AS type, e.id, e.amount_cents, e.spent_on AS day, e.label, FALSE AS recurring
            FROM expense e
            WHERE e.household_id = :householdId AND e.spent_on BETWEEN :fromDay AND :toDay
              AND NOT EXISTS (SELECT 1 FROM bank_operation b WHERE b.expense_id = e.id)
            UNION ALL
            SELECT 'INCOME' AS type, i.id, i.amount_cents, i.received_on AS day, i.label,
                   EXISTS (SELECT 1 FROM charge_income c WHERE c.income_id = i.id) AS recurring
            FROM income i
            WHERE i.household_id = :householdId AND i.received_on BETWEEN :fromDay AND :toDay
              AND NOT EXISTS (SELECT 1 FROM bank_operation b WHERE b.income_id = i.id)""")
    List<ImportCandidateRow> findCandidates(UUID householdId, LocalDate fromDay, LocalDate toDay);

    @Query("SELECT * FROM category_rule WHERE household_id = :householdId AND kind = :kind")
    List<CategoryRuleEntity> findRules(UUID householdId, String kind);

    @Query("""
            INSERT INTO category_rule (household_id, kind, merchant_key, category_id)
            VALUES (:householdId, :kind, :merchantKey, :categoryId)
            ON CONFLICT (household_id, kind, merchant_key) DO UPDATE SET category_id = EXCLUDED.category_id""")
    void upsertRule(UUID householdId, String kind, String merchantKey, UUID categoryId);
}
