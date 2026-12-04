package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ImportStatement;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportLineInput;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportStatementCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports.Settlement;
import io.github.doriangrelu.lifemanager.budget.application.port.out.HouseholdMembers;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.ImportJournal;
import io.github.doriangrelu.lifemanager.budget.application.service.ImportedLineRecorder;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.MemberId;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.ArrayList;

/**
 * Applique les décisions du membre sur un relevé, en une transaction. Chaque opération est réservée par son
 * empreinte avant tout : déjà enregistrée (import précédent, double envoi), elle ne crée rien.
 * Les catégories choisies sont retenues pour les imports suivants, et le bilan des propositions est gardé.
 */
@Singleton
class ImportStatementUseCase implements ImportStatement {

    private final BudgetAccess access;
    private final HouseholdMembers members;
    private final ImportedLineRecorder recorder;
    private final ImportJournal journal;

    ImportStatementUseCase(BudgetAccess access, HouseholdMembers members, ImportedLineRecorder recorder,
                           ImportJournal journal) {
        this.access = access;
        this.members = members;
        this.recorder = recorder;
        this.journal = journal;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public int importLines(ImportStatementCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var holder = new MemberId(command.payerId());
        if (!members.isMember(household, holder)) {
            throw new InvalidValueException("Le titulaire du compte doit être membre du foyer");
        }
        int created = 0;
        var imported = new ArrayList<ImportLineInput>();
        for (var line : command.lines()) {
            if (journal.claim(household, line)) {
                var settlement = apply(household, holder, line);
                journal.settle(household, line, settlement);
                imported.add(line);
                created += "IMPORTED".equals(settlement.status()) ? 1 : 0;
            }
        }
        journal.recordFeedback(household, imported);
        return created;
    }

    private Settlement apply(HouseholdId household, MemberId holder, ImportLineInput line) {
        return switch (line.decision()) {
            case "IMPORT" -> recorder.create(household, holder, line);
            case "MATCH" -> recorder.match(household, line);
            case "LINK_RECURRING", "IGNORE" -> new Settlement("LINK_RECURRING".equals(line.decision())
                    ? "MATCHED" : "IGNORED", null, null);
            default -> throw new InvalidValueException("Décision inconnue : " + line.decision());
        };
    }
}
