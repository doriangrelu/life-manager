package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.util.List;

/**
 * Tout le classement d'un foyer.
 *
 * @param groups      commerçants à classer, avec la proposition de l'appli
 * @param rules       règles apprises par commerçant
 * @param imports     bilans des derniers imports, le plus récent d'abord
 * @param suggestions catégories suggérées
 */
public record ClassificationOverview(List<GroupToClassify> groups, List<LearnedRule> rules,
                                     List<ImportFeedback> imports, List<CategorySuggestion> suggestions) {

    public ClassificationOverview {
        groups = List.copyOf(groups);
        rules = List.copyOf(rules);
        imports = List.copyOf(imports);
        suggestions = List.copyOf(suggestions);
    }
}
