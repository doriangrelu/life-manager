package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ClassificationOverview;

import java.util.UUID;

/** Vue complète du classement d'un foyer. */
public interface GetClassification {

    ClassificationOverview get(String requesterId, UUID householdId);
}
