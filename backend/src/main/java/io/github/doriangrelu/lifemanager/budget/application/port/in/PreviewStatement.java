package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.PreviewStatementCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.StatementPreview;

/** Lit un relevé et propose une décision par opération, sans rien enregistrer. */
public interface PreviewStatement {

    StatementPreview preview(PreviewStatementCommand command);
}
