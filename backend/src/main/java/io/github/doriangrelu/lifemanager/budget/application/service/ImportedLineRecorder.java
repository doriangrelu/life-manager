package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportLineInput;
import io.github.doriangrelu.lifemanager.budget.application.port.out.BankImports.Settlement;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ExpenseRepository;
import io.github.doriangrelu.lifemanager.budget.application.port.out.IncomeRepository;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Expense;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Income;
import io.github.doriangrelu.lifemanager.budget.domain.exception.ExpenseNotFoundException;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Beneficiary;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.ExpenseDetails;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.ExpenseId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.ExpenseLabel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.IncomeDetails;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.IncomeId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.MemberId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Money;
import io.github.doriangrelu.lifemanager.kernel.application.port.out.DomainEventPublisher;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import jakarta.inject.Singleton;

import java.time.Clock;

/**
 * Applique la décision du membre sur une opération du relevé (à appeler dans une transaction) : crée la dépense ou
 * la rentrée, ou la relie à une existante (une rentrée récurrente prend alors le montant réel du relevé).
 */
@Singleton
public class ImportedLineRecorder {

    private final CategoryResolver categories;
    private final ExpenseRepository expenses;
    private final IncomeRepository incomes;
    private final DomainEventPublisher events;
    private final Clock clock;

    ImportedLineRecorder(CategoryResolver categories, ExpenseRepository expenses, IncomeRepository incomes,
                         DomainEventPublisher events, Clock clock) {
        this.categories = categories;
        this.expenses = expenses;
        this.incomes = incomes;
        this.events = events;
        this.clock = clock;
    }

    /** Crée la dépense (débit) ou la rentrée (crédit) pour tout le foyer, payée ou reçue par {@code holder}. */
    public Settlement create(HouseholdId household, MemberId holder, ImportLineInput line) {
        var amount = Money.ofCents(Math.abs(line.amountCents()));
        var label = ExpenseLabel.ofNullable(line.label());
        if (line.amountCents() > 0) {
            var category = categories.resolve(household, CategoryKind.INCOME, line.categoryId(), line.newCategoryName());
            var income = Income.record(IncomeId.newId(), household,
                    new IncomeDetails(amount, category, line.date(), new Beneficiary.Member(holder), label), holder, clock);
            incomes.save(income);
            return new Settlement("IMPORTED", null, income.id().value());
        }
        var category = categories.resolve(household, CategoryKind.EXPENSE, line.categoryId(), line.newCategoryName());
        var expense = Expense.record(ExpenseId.newId(), household,
                new ExpenseDetails(amount, category, line.date(), holder, Beneficiary.SHARED, label, null), holder, clock);
        expenses.save(expense);
        events.publishEventsOf(expense);
        return new Settlement("IMPORTED", expense.id().value(), null);
    }

    /** Relie l'opération à une dépense ou une rentrée du foyer ; une rentrée prend le montant du relevé. */
    public Settlement match(HouseholdId household, ImportLineInput line) {
        if (line.matchId() == null) {
            throw new InvalidValueException("Indiquez la dépense ou la rentrée à rapprocher");
        }
        if (line.amountCents() < 0) {
            expenses.findById(new ExpenseId(line.matchId())).filter(e -> e.belongsTo(household))
                    .orElseThrow(ExpenseNotFoundException::new);
            return new Settlement("MATCHED", line.matchId(), null);
        }
        var income = incomes.findById(new IncomeId(line.matchId())).filter(i -> i.belongsTo(household))
                .orElseThrow(() -> new InvalidValueException("Rentrée à rapprocher introuvable"));
        var details = income.details();
        var real = Money.ofCents(line.amountCents());
        if (!details.amount().equals(real)) {
            income.correct(new IncomeDetails(real, details.categoryId(), details.receivedOn(), details.receivedBy(),
                    details.label()), clock);
            incomes.save(income);
        }
        return new Settlement("MATCHED", null, income.id().value());
    }
}
