package io.github.doriangrelu.lifemanager.budget.application.port.in;

import java.util.UUID;

/** Nombre de dépenses à classer d'un foyer (badge). */
public interface CountToClassify {

    int count(String requesterId, UUID householdId);
}
