package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.UndoClassificationCommand;

/** Défait le dernier classement d'un commerçant (classement à la chaîne) : catégories, marques et règle d'avant. */
public interface UndoClassification {

    void undo(UndoClassificationCommand command);
}
