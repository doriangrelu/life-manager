package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportStatementCommand;

/** Applique les décisions du membre sur un relevé ; renvoie le nombre de dépenses et rentrées créées. */
public interface ImportStatement {

    int importLines(ImportStatementCommand command);
}
