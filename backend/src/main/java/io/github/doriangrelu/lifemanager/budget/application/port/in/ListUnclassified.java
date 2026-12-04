package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;

import java.util.List;
import java.util.UUID;

/** Dépenses importées restées en « Autre », par commerçant (le plus fréquent d'abord). */
public interface ListUnclassified {

    List<UnclassifiedGroup> list(String requesterId, UUID householdId);
}
