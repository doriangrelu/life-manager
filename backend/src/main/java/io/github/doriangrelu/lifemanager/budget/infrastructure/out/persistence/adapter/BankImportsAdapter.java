package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.adapter;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportedExpense;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.entity.CategoryRuleEntity;
import io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.repository.BankImportJdbcRepository;
import jakarta.inject.Singleton;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Implémente la mémoire des imports de relevés avec PostgreSQL (tables bank_operation et category_rule). */
@Singleton
class BankImportsAdapter implements BankImports {

    private final BankImportJdbcRepository table;

    BankImportsAdapter(BankImportJdbcRepository table) {
        this.table = table;
    }

    @Override
    public Set<String> knownFingerprints(HouseholdId household, Collection<String> fingerprints) {
        return fingerprints.isEmpty() ? Set.of() : new HashSet<>(table.findKnown(household.value(), fingerprints));
    }

    @Override
    public boolean claim(HouseholdId household, String fingerprint, String merchantKey, LocalDate operatedOn,
                         Instant at) {
        var key = merchantKey == null || merchantKey.isBlank() ? null : merchantKey;
        return table.insertIfAbsent(household.value(), fingerprint, key, operatedOn, at) == 1;
    }

    @Override
    public List<ImportedExpense> importedExpenses(HouseholdId household, UUID categoryId) {
        return table.findImportedExpenses(household.value(), categoryId).stream()
                .map(row -> new ImportedExpense(row.expenseId(), row.merchantKey(), row.label(), row.amountCents(),
                        row.day()))
                .toList();
    }

    @Override
    public void settle(HouseholdId household, String fingerprint, Settlement settlement) {
        table.settle(household.value(), fingerprint, settlement.status(), settlement.expenseId(),
                settlement.incomeId());
    }

    @Override
    public List<ImportCandidate> unlinkedCandidates(HouseholdId household, LocalDate from, LocalDate to) {
        return table.findCandidates(household.value(), from, to).stream()
                .map(row -> new ImportCandidate(row.type(), row.id(), row.amountCents(), row.day(), row.label(),
                        row.recurring()))
                .toList();
    }

    @Override
    public Map<String, UUID> rules(HouseholdId household, CategoryKind kind) {
        return table.findRules(household.value(), kind.name()).stream()
                .collect(Collectors.toMap(CategoryRuleEntity::merchantKey, CategoryRuleEntity::categoryId,
                        (first, second) -> second));
    }

    @Override
    public void learn(HouseholdId household, CategoryKind kind, String merchantKey, UUID categoryId) {
        if (merchantKey != null && !merchantKey.isBlank()) {
            table.upsertRule(household.value(), kind.name(), merchantKey, categoryId);
        }
    }
}
