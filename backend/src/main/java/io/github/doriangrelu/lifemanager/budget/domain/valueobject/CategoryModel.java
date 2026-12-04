package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Petit modèle local qui apprend les catégories du foyer : classifieur bayésien naïf sur les mots du libellé, sans
 * préférence pour les grosses catégories (chaque catégorie part à égalité). Construit à la demande à partir des
 * dépenses déjà classées, il reste toujours à jour. La confiance sort en pour cent entier.
 */
public final class CategoryModel {

    private static final int LIKELY_PERCENT = 75;
    private static final int CHECK_PERCENT = 50;
    private static final int LIKELY_EXAMPLES = 2;
    private static final int HUNDRED = 100;

    /** Dépense classée qui sert d'exemple : son libellé et sa catégorie. */
    public record Example(String label, UUID categoryId) {
    }

    // mot → catégorie → nombre de dépenses de la catégorie qui contiennent ce mot
    private final Map<String, Map<UUID, Integer>> counts;
    private final Set<UUID> categories;

    private CategoryModel(Map<String, Map<UUID, Integer>> counts, Set<UUID> categories) {
        this.counts = counts;
        this.categories = categories;
    }

    public static CategoryModel train(Collection<Example> examples) {
        var counts = new HashMap<String, Map<UUID, Integer>>();
        var categories = new HashSet<UUID>();
        for (var example : examples) {
            categories.add(example.categoryId());
            for (var word : LabelWords.of(example.label())) {
                counts.computeIfAbsent(word, w -> new HashMap<>()).merge(example.categoryId(), 1, Integer::sum);
            }
        }
        return new CategoryModel(counts, Set.copyOf(categories));
    }

    /** Catégorie proposée pour ce libellé ; {@link CategoryGuess#NONE} si aucun mot n'est connu ou si le doute est trop grand. */
    public CategoryGuess guess(String label) {
        var words = LabelWords.of(label).stream().filter(counts::containsKey).toList();
        if (words.isEmpty()) {
            return CategoryGuess.NONE;
        }
        var scores = scores(words);
        var best = scores.entrySet().stream()
                .max(Map.Entry.<UUID, Double>comparingByValue().thenComparing(e -> e.getKey().toString()))
                .orElseThrow().getKey();
        return level(best, percent(scores, best), words);
    }

    // Somme des log P(catégorie | mot) ; lissage : chaque mot laisse un peu de doute à chaque catégorie.
    private Map<UUID, Double> scores(List<String> words) {
        double doubt = 1.0 / categories.size();
        var scores = new HashMap<UUID, Double>();
        for (var category : categories) {
            double score = 0;
            for (var word : words) {
                var perCategory = counts.get(word);
                int total = perCategory.values().stream().mapToInt(Integer::intValue).sum();
                score += Math.log((perCategory.getOrDefault(category, 0) + doubt) / (total + 1));
            }
            scores.put(category, score);
        }
        return scores;
    }

    // Probabilité de la meilleure catégorie, en pour cent entier.
    private static int percent(Map<UUID, Double> scores, UUID best) {
        double top = scores.get(best);
        double sum = scores.values().stream().mapToDouble(score -> Math.exp(score - top)).sum();
        return (int) Math.round(HUNDRED / sum);
    }

    private CategoryGuess level(UUID best, int percent, List<String> words) {
        var word = words.stream()
                .max(Comparator.comparingInt((String w) -> counts.get(w).getOrDefault(best, 0)))
                .orElseThrow();
        int examples = counts.get(word).getOrDefault(best, 0);
        if (percent >= LIKELY_PERCENT && examples >= LIKELY_EXAMPLES) {
            return new CategoryGuess(best, Confidence.LIKELY, percent, word, examples);
        }
        if (percent >= CHECK_PERCENT && examples >= 1) {
            return new CategoryGuess(best, Confidence.CHECK, percent, word, examples);
        }
        return CategoryGuess.NONE;
    }
}
