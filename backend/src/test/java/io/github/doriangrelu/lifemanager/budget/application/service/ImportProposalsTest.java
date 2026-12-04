package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ImportProposalsTest {

    private static final LocalDate DAY = LocalDate.of(2026, 11, 23);
    private static final UUID COURSES = UUID.randomUUID();

    @Test
    void ignores_internal_transfers_savings_and_withdrawals() {
        var proposals = proposals(List.of());
        assertThat(proposals.propose(line(OperationKind.TRANSFER_OUT, -50000, "virement emis web m.ou mme testeur jean"))
                .reason()).isEqualTo("INTERNAL_TRANSFER");
        assertThat(proposals.propose(line(OperationKind.SAVING, -30000, "souscription")).reason()).isEqualTo("SAVING");
        assertThat(proposals.propose(line(OperationKind.WITHDRAWAL, -9000, "retrait")).decision()).isEqualTo("IGNORE");
        assertThat(proposals.propose(line(OperationKind.TRANSFER_OUT, -6500, "virement emis wero vers agathe"))
                .decision()).isEqualTo("IMPORT");
    }

    @Test
    void matches_the_same_amount_within_four_days_only_once() {
        var expense = candidate("EXPENSE", 2999, DAY.minusDays(1), false);
        var proposals = proposals(List.of(expense));

        var first = proposals.propose(line(OperationKind.DIRECT_DEBIT, -2999, "prelevement orange"));
        var second = proposals.propose(line(OperationKind.DIRECT_DEBIT, -2999, "prelevement orange"));

        assertThat(first.decision()).isEqualTo("MATCH");
        assertThat(first.match().id()).isEqualTo(expense.id());
        assertThat(second.decision()).isEqualTo("IMPORT");
    }

    @Test
    void asks_to_confirm_a_salary_close_to_a_recurring_income() {
        var salary = candidate("INCOME", 305000, DAY.minusDays(3), true);
        var proposals = proposals(List.of(salary, candidate("INCOME", 306000, DAY, false)));

        var line = proposals.propose(line(OperationKind.TRANSFER_IN, 306272, "virement salaires"));

        assertThat(line.decision()).isEqualTo("CONFIRM");
        assertThat(line.match().id()).isEqualTo(salary.id());
    }

    @Test
    void proposes_the_learned_category_then_the_starting_rules() {
        var proposals = proposals(List.of());
        assertThat(proposals.propose(line(OperationKind.CARD, -1787, "intermarche")).categoryId()).isEqualTo(COURSES);
        var refund = proposals.propose(line(OperationKind.REFUND, 7797, "avoir"));
        assertThat(refund.newCategoryName()).isEqualTo("Remboursement");
    }

    private static ImportProposals proposals(List<ImportCandidate> candidates) {
        var expenses = new HouseholdGuesser(Map.of(), CategoryModel.train(List.of()), Map.of("intermarche", COURSES));
        return new ImportProposals(ImportProposals.words("Jean Testeur"), new ArrayList<>(candidates), expenses,
                Map.of());
    }

    private static BankLine line(OperationKind kind, long cents, String raw) {
        var key = raw.substring(raw.lastIndexOf(' ') + 1);
        return new BankLine("fp-" + UUID.randomUUID(), DAY, cents, kind, key, key, raw);
    }

    private static ImportCandidate candidate(String type, long cents, LocalDate day, boolean recurring) {
        return new ImportCandidate(type, UUID.randomUUID(), cents, day, "x", recurring);
    }
}
