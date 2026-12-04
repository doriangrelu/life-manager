package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.RuleCommand;

/** Oublie une règle apprise. */
public interface DeleteRule {

    void delete(RuleCommand command);
}
