package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Petit modèle local qui apprend les catégories du foyer : classifieur bayésien naïf sur les mots du libellé, sans
 * préférence pour les grosses catégories (chaque catégorie part à égalité). Construit à la demande à partir des
 * dépenses déjà classées, il reste toujours à jour. La confiance sort en pour cent entier.
 * Indices en plus des mots : la tranche de montant (demi-poids, jamais seule), les mots tronqués par la banque
 * (début commun de 5 lettres), et les dépenses classées ou corrigées à la main, qui comptent double.
 */
public final class CategoryModel {

    private static final int LIKELY_PERCENT = 75;
    private static final int STRICT_LIKELY_PERCENT = 90;
    private static final int CHECK_PERCENT = 50;
    private static final int LIKELY_EXAMPLES = 2;
    private static final int HUNDRED = 100;
    private static final int MIN_PREFIX = 5;
    // Le montant compte pour un demi-mot : son score est divisé par 2.
    private static final int AMOUNT_DIVISOR = 2;
    private static final String AMOUNT = "#montant";
    // Bornes des tranches de montant, en centimes : 10 €, 30 €, 80 €, 200 €, 600 €.
    private static final long[] BANDS = {1_000, 3_000, 8_000, 20_000, 60_000};

    /**
     * Dépense classée qui sert d'exemple.
     *
     * @param amountCents montant en centimes (0 si inconnu : pas d'indice de montant)
     * @param corrected   catégorie choisie ou corrigée à la main : l'exemple compte double
     */
    public record Example(String label, UUID categoryId, long amountCents, boolean corrected) {

        public Example(String label, UUID categoryId) {
            this(label, categoryId, 0, false);
        }

        int weight() {
            return corrected ? 2 : 1;
        }
    }

    // mot → catégorie → poids (une dépense corrigée compte double) ; dépenses réelles à part, pour l'explication
    private final Map<String, Map<UUID, Integer>> weights;
    private final Map<String, Map<UUID, Integer>> examples;
    private final Map<UUID, Integer> perCategory;
    private final List<String> vocabulary;
    private final int likelyPercent;

    private CategoryModel(Map<String, Map<UUID, Integer>> weights, Map<String, Map<UUID, Integer>> examples,
                          Map<UUID, Integer> perCategory, boolean strict) {
        this.weights = weights;
        this.examples = examples;
        this.perCategory = perCategory;
        this.vocabulary = weights.keySet().stream().filter(w -> !w.startsWith("#")).sorted().toList();
        this.likelyPercent = strict ? STRICT_LIKELY_PERCENT : LIKELY_PERCENT;
    }

    public static CategoryModel train(Collection<Example> examples) {
        return train(examples, false);
    }

    /** @param strict vrai après beaucoup de propositions changées : « probable » demande alors 90 % de confiance */
    public static CategoryModel train(Collection<Example> examples, boolean strict) {
        var weights = new HashMap<String, Map<UUID, Integer>>();
        var counts = new HashMap<String, Map<UUID, Integer>>();
        var perCategory = new HashMap<UUID, Integer>();
        for (var example : examples) {
            perCategory.merge(example.categoryId(), example.weight(), Integer::sum);
            var features = new ArrayList<>(LabelWords.of(example.label()));
            amountFeature(example.amountCents()).ifPresent(features::add);
            for (var feature : features) {
                weights.computeIfAbsent(feature, f -> new HashMap<>()).merge(example.categoryId(), example.weight(),
                        Integer::sum);
                counts.computeIfAbsent(feature, f -> new HashMap<>()).merge(example.categoryId(), 1, Integer::sum);
            }
        }
        return new CategoryModel(weights, counts, Map.copyOf(perCategory), strict);
    }

    /** Catégorie proposée pour ce libellé ; {@link CategoryGuess#NONE} si aucun mot n'est connu ou si le doute est trop grand. */
    public CategoryGuess guess(String label) {
        return guess(label, 0);
    }

    /** Idem, avec le montant comme indice de plus (0 : inconnu). */
    public CategoryGuess guess(String label, long amountCents) {
        var words = knownWords(label);
        if (words.isEmpty()) {
            return CategoryGuess.NONE;
        }
        var scores = scores(words, amountCents);
        var best = best(scores);
        return level(best, percent(scores, best), words);
    }

    /** Catégories de la plus probable à la moins probable pour ce libellé ; vide si aucun mot n'est connu. */
    public List<UUID> ranking(String label, long amountCents) {
        var words = knownWords(label);
        if (words.isEmpty()) {
            return List.of();
        }
        var scores = scores(words, amountCents);
        return scores.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()
                        .thenComparing(e -> e.getKey().toString()))
                .map(Map.Entry::getKey).toList();
    }

    /** Catégories du foyer, de la plus utilisée à la moins utilisée. */
    public List<UUID> popular() {
        return perCategory.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed()
                        .thenComparing(e -> e.getKey().toString()))
                .map(Map.Entry::getKey).toList();
    }

    // Mots du libellé connus du modèle ; un mot inconnu prend le mot connu qui commence pareil (mot tronqué).
    private List<String> knownWords(String label) {
        return LabelWords.of(label).stream()
                .map(word -> weights.containsKey(word) ? Optional.of(word) : sameStart(word))
                .flatMap(Optional::stream).distinct().toList();
    }

    private Optional<String> sameStart(String word) {
        if (word.length() < MIN_PREFIX) {
            return Optional.empty();
        }
        return vocabulary.stream()
                .filter(known -> known.length() >= MIN_PREFIX && (known.startsWith(word) || word.startsWith(known)))
                .min(Comparator.comparingInt((String known) -> Math.abs(known.length() - word.length())));
    }

    // Somme des log P(catégorie | indice) ; lissage : chaque indice laisse un peu de doute à chaque catégorie.
    private Map<UUID, Double> scores(List<String> words, long amountCents) {
        var scores = new HashMap<UUID, Double>();
        var amount = amountFeature(amountCents).filter(weights::containsKey);
        for (var category : perCategory.keySet()) {
            double score = 0;
            for (var word : words) {
                score += logChance(word, category);
            }
            if (amount.isPresent()) {
                score += logChance(amount.get(), category) / AMOUNT_DIVISOR;
            }
            scores.put(category, score);
        }
        return scores;
    }

    private double logChance(String feature, UUID category) {
        var byCategory = weights.get(feature);
        int total = byCategory.values().stream().mapToInt(Integer::intValue).sum();
        return Math.log((byCategory.getOrDefault(category, 0) + 1.0 / perCategory.size()) / (total + 1));
    }

    private static UUID best(Map<UUID, Double> scores) {
        return scores.entrySet().stream()
                .max(Map.Entry.<UUID, Double>comparingByValue().thenComparing(e -> e.getKey().toString()))
                .orElseThrow().getKey();
    }

    // Probabilité de la meilleure catégorie, en pour cent entier.
    private static int percent(Map<UUID, Double> scores, UUID best) {
        double top = scores.get(best);
        double sum = scores.values().stream().mapToDouble(score -> Math.exp(score - top)).sum();
        return (int) Math.round(HUNDRED / sum);
    }

    private CategoryGuess level(UUID best, int percent, List<String> words) {
        var word = words.stream()
                .max(Comparator.comparingInt((String w) -> weights.get(w).getOrDefault(best, 0)))
                .orElseThrow();
        int weight = weights.get(word).getOrDefault(best, 0);
        int count = examples.get(word).getOrDefault(best, 0);
        if (percent >= likelyPercent && weight >= LIKELY_EXAMPLES) {
            return new CategoryGuess(best, Confidence.LIKELY, percent, word, count);
        }
        if (percent >= CHECK_PERCENT && weight >= 1) {
            return new CategoryGuess(best, Confidence.CHECK, percent, word, count);
        }
        return CategoryGuess.NONE;
    }

    private static Optional<String> amountFeature(long amountCents) {
        if (amountCents <= 0) {
            return Optional.empty();
        }
        int band = 0;
        while (band < BANDS.length && amountCents >= BANDS[band]) {
            band++;
        }
        return Optional.of(AMOUNT + band);
    }
}
