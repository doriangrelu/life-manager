package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.util.UUID;

/** Règle apprise : les dépenses de ce commerçant vont dans cette catégorie. */
public record LearnedRule(String key, UUID categoryId) {
}
