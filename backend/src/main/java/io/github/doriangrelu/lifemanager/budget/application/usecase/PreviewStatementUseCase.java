package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.PreviewStatement;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.PreviewStatementCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.StatementPreview;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.StatementReader;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.CategoryGuesser;
import io.github.doriangrelu.lifemanager.budget.application.service.ImportProposals;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lit un relevé du foyer et propose une décision par opération jamais vue ; rien n'est enregistré. */
@Singleton
class PreviewStatementUseCase implements PreviewStatement {

    private static final int MATCH_MARGIN_DAYS = 7;

    private final BudgetAccess access;
    private final StatementReader reader;
    private final BankImports imports;
    private final CategoryGuesser guesser;

    PreviewStatementUseCase(BudgetAccess access, StatementReader reader, BankImports imports,
                            CategoryGuesser guesser) {
        this.access = access;
        this.reader = reader;
        this.imports = imports;
        this.guesser = guesser;
    }

    @Override
    @Transactional(transactionManager = "budget", readOnly = true)
    public StatementPreview preview(PreviewStatementCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var lines = reader.read(command.content());
        var known = imports.knownFingerprints(household, lines.stream().map(BankLine::fingerprint).toList());
        var fresh = lines.stream().filter(line -> !known.contains(line.fingerprint())).toList();
        if (fresh.isEmpty()) {
            return new StatementPreview(List.of(), lines.size());
        }
        var proposals = proposals(household, fresh, command.holderName());
        return new StatementPreview(fresh.stream().map(proposals::propose).toList(), lines.size() - fresh.size());
    }

    private ImportProposals proposals(HouseholdId household, List<BankLine> lines, String holderName) {
        var from = lines.stream().map(BankLine::date).min(Comparator.naturalOrder()).orElseThrow();
        var to = lines.stream().map(BankLine::date).max(Comparator.naturalOrder()).orElseThrow();
        var candidates = new ArrayList<>(imports.unlinkedCandidates(household, from.minusDays(MATCH_MARGIN_DAYS),
                to.plusDays(MATCH_MARGIN_DAYS)));
        return new ImportProposals(ImportProposals.words(holderName == null ? "" : holderName), candidates,
                guesser.forHousehold(household), imports.rules(household, CategoryKind.INCOME));
    }
}
