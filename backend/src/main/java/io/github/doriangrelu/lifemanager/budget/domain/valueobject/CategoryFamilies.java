package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.List;
import java.util.Optional;

/**
 * Petit dictionnaire intégré de familles de dépenses, pour suggérer des catégories à créer. Chaque terme (mot ou
 * expression, sans accents, en minuscules) est cherché dans la clé du commerçant, mot entier. Modifiable ici.
 */
public final class CategoryFamilies {

    /** Famille : nom de la catégorie à suggérer et termes qui la reconnaissent. */
    public record Family(String name, List<String> terms) {

        boolean matches(String merchantKey) {
            var padded = " " + merchantKey + " ";
            return terms.stream().anyMatch(term -> padded.contains(" " + term + " "));
        }
    }

    public static final List<Family> ALL = List.of(
            new Family("Bricolage", List.of("leroy merlin", "castorama", "brico", "bricomarche", "bricorama",
                    "bricolage", "brico depot", "weldom", "gedimat", "point p", "mr bricolage")),
            new Family("Animaux", List.of("animalerie", "maxi zoo", "zooplus", "zoomalia", "veterinaire",
                    "croquettes", "animalis", "tom co")),
            new Family("Sport", List.of("decathlon", "intersport", "go sport", "sport", "basic fit", "fitness",
                    "keepcool", "piscine", "neoness", "salle de sport")),
            new Family("Santé", List.of("pharmacie", "medecin", "docteur", "dentiste", "kine", "laboratoire",
                    "opticien", "optique", "ophtalmo", "hopital", "clinique", "doctolib", "osteopathe")),
            new Family("Carburant", List.of("total", "totalenergies", "esso", "shell", "avia", "carburant",
                    "station service", "bp", "intermarche carburant", "leclerc carburant")),
            new Family("Enfants", List.of("creche", "nounou", "pajemploi", "cantine", "jouet", "jouets", "king jouet",
                    "vertbaudet", "cyrillus", "orchestra", "la grande recre", "picwictoys", "okaidi", "jacadi")),
            new Family("Restaurants", List.of("restaurant", "mcdonald", "mcdonalds", "mc donald", "burger", "kfc",
                    "pizza", "pizzeria", "sushi", "brasserie", "deliveroo", "uber eats", "bistrot", "creperie",
                    "kebab", "o tacos", "starbucks")),
            new Family("Voyages", List.of("sncf", "airbnb", "booking", "hotel", "air france", "easyjet", "ryanair",
                    "transavia", "ouigo", "blablacar", "camping", "trainline", "vueling", "flixbus", "expedia")),
            new Family("Vêtements", List.of("zara", "h m", "kiabi", "celio", "jules", "uniqlo", "primark", "vinted",
                    "zalando", "la halle", "bershka", "promod", "gemo", "eram", "courir", "foot locker", "chaussures")),
            new Family("Informatique", List.of("ldlc", "boulanger", "fnac", "darty", "materiel net", "apple",
                    "steam", "rue du commerce", "grosbill", "topachat", "ovh")));

    private CategoryFamilies() {
    }

    /** Famille du commerçant, s'il en reconnaît une (la première de la liste l'emporte). */
    public static Optional<Family> of(String merchantKey) {
        if (merchantKey == null || merchantKey.isBlank()) {
            return Optional.empty();
        }
        return ALL.stream().filter(family -> family.matches(merchantKey)).findFirst();
    }

    /** Famille de ce nom (sans tenir compte des majuscules). */
    public static Optional<Family> named(String name) {
        return ALL.stream().filter(family -> family.name().equalsIgnoreCase(name)).findFirst();
    }
}
