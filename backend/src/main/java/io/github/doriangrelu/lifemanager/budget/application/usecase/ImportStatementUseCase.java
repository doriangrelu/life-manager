package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ImportStatement;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportLineInput;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportStatementCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports.Settlement;
import io.github.doriangrelu.lifemanager.budget.application.port.out.HouseholdMembers;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.ImportedLineRecorder;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.MemberId;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.time.Clock;

/**
 * Applique les décisions du membre sur un relevé, en une transaction. Chaque opération est réservée par son
 * empreinte avant tout : déjà enregistrée (import précédent, double envoi), elle ne crée rien.
 * Les catégories choisies sont retenues pour les imports suivants.
 */
@Singleton
class ImportStatementUseCase implements ImportStatement {

    private final BudgetAccess access;
    private final HouseholdMembers members;
    private final BankImports imports;
    private final ImportedLineRecorder recorder;
    private final Clock clock;

    ImportStatementUseCase(BudgetAccess access, HouseholdMembers members, BankImports imports,
                           ImportedLineRecorder recorder, Clock clock) {
        this.access = access;
        this.members = members;
        this.imports = imports;
        this.recorder = recorder;
        this.clock = clock;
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
        for (var line : command.lines()) {
            if (imports.claim(household, line.fingerprint(), line.merchantKey(), line.date(), clock.instant())) {
                var settlement = apply(household, holder, line);
                imports.settle(household, line.fingerprint(), settlement);
                created += "IMPORTED".equals(settlement.status()) ? 1 : 0;
            }
        }
        return created;
    }

    private Settlement apply(HouseholdId household, MemberId holder, ImportLineInput line) {
        return switch (line.decision()) {
            case "IMPORT" -> learn(household, line, recorder.create(household, holder, line));
            case "MATCH" -> recorder.match(household, line);
            case "LINK_RECURRING", "IGNORE" -> new Settlement("LINK_RECURRING".equals(line.decision())
                    ? "MATCHED" : "IGNORED", null, null);
            default -> throw new InvalidValueException("Décision inconnue : " + line.decision());
        };
    }

    // La catégorie choisie devient la règle du marchand (seulement une catégorie existante).
    private Settlement learn(HouseholdId household, ImportLineInput line, Settlement settlement) {
        if (line.categoryId() != null) {
            var kind = line.amountCents() > 0 ? CategoryKind.INCOME : CategoryKind.EXPENSE;
            imports.learn(household, kind, line.merchantKey(), line.categoryId());
        }
        return settlement;
    }
}
