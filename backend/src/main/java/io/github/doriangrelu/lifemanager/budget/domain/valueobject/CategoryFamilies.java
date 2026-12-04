package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Connaissances de départ : dictionnaire intégré de familles de dépenses (données dans {@link FamilyDictionary}).
 * Chaque terme est cherché dans la clé du commerçant, mot entier. Une enseigne connue est un indice fort, un mot
 * générique (« pharmacie », « garage »…) un indice faible. Une famille propose la première catégorie du foyer qui
 * porte l'un de ses noms (sans tenir compte des accents) ; sinon elle suggère de créer la catégorie de son nom.
 */
public final class CategoryFamilies {

    /**
     * Famille de dépenses.
     *
     * @param name          nom de la catégorie à suggérer
     * @param categoryNames catégories du foyer qui conviennent, par ordre de préférence (la première est {@code name})
     * @param brands        enseignes et organismes reconnus (indice fort)
     * @param generic       mots génériques (indice faible)
     */
    public record Family(String name, List<String> categoryNames, List<String> brands, List<String> generic) {

        /** Terme reconnu dans la clé du commerçant : la plus longue enseigne, sinon le plus long mot générique. */
        public Optional<Match> match(String merchantKey) {
            var padded = " " + merchantKey + " ";
            var brand = longest(brands, padded);
            return brand.isPresent() ? brand.map(term -> new Match(this, term, false))
                    : longest(generic, padded).map(term -> new Match(this, term, true));
        }

        private static Optional<String> longest(List<String> terms, String padded) {
            return terms.stream().filter(term -> padded.contains(" " + term + " "))
                    .max(Comparator.comparingInt(String::length));
        }
    }

    /**
     * Famille reconnue pour un commerçant.
     *
     * @param weak vrai pour un mot générique (la proposition reste « à vérifier »)
     */
    public record Match(Family family, String term, boolean weak) {
    }

    public static final List<Family> ALL = FamilyDictionary.families();

    private CategoryFamilies() {
    }

    /** Familles qui reconnaissent ce commerçant : enseignes d'abord, terme le plus long d'abord, puis l'ordre du dictionnaire. */
    public static List<Match> matching(String merchantKey) {
        if (merchantKey == null || merchantKey.isBlank()) {
            return List.of();
        }
        return ALL.stream().map(family -> family.match(merchantKey)).flatMap(Optional::stream)
                .sorted(Comparator.comparing(Match::weak).thenComparing(m -> -m.term().length()))
                .toList();
    }

    /** Famille du commerçant, s'il en reconnaît une. */
    public static Optional<Family> of(String merchantKey) {
        return matching(merchantKey).stream().findFirst().map(Match::family);
    }

    /** Famille de ce nom (sans tenir compte des majuscules). */
    public static Optional<Family> named(String name) {
        return ALL.stream().filter(family -> family.name().equalsIgnoreCase(name)).findFirst();
    }

    /**
     * Catégorie du foyer de chaque famille : la première de ses noms parmi les catégories actives.
     *
     * @param activeByName catégories actives du foyer, par nom (majuscules et accents indifférents)
     * @return nom de famille → catégorie ; une famille sans catégorie correspondante n'y figure pas
     */
    public static Map<String, UUID> categoriesFor(Map<String, UUID> activeByName) {
        var plain = new HashMap<String, UUID>();
        activeByName.forEach((name, id) -> plain.put(OperationKind.plain(name), id));
        var result = new HashMap<String, UUID>();
        for (var family : ALL) {
            family.categoryNames().stream()
                    .map(name -> plain.get(OperationKind.plain(name)))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .ifPresent(id -> result.put(family.name(), id));
        }
        return result;
    }
}
