package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.RuleCommand;

/** Change la catégorie d'une règle apprise (imports suivants seulement). */
public interface ChangeRule {

    void change(RuleCommand command);
}
