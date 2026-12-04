package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Connaissances de départ : petit dictionnaire intégré de familles de dépenses (grandes enseignes, organismes).
 * Chaque terme (mot ou expression, sans accents, en minuscules) est cherché dans la clé du commerçant, mot entier.
 * Une famille propose la première catégorie du foyer qui porte l'un de ses noms ; sinon elle suggère de créer la
 * catégorie de son nom. L'ordre compte : la première famille reconnue l'emporte. Modifiable ici.
 */
public final class CategoryFamilies {

    /**
     * Famille de dépenses.
     *
     * @param name           nom de la catégorie à suggérer
     * @param categoryNames  catégories du foyer qui conviennent, par ordre de préférence (la première est {@code name})
     * @param terms          termes qui la reconnaissent
     */
    public record Family(String name, List<String> categoryNames, List<String> terms) {

        /** Terme reconnu dans la clé du commerçant, s'il y en a un. */
        public Optional<String> matchedTerm(String merchantKey) {
            var padded = " " + merchantKey + " ";
            return terms.stream().filter(term -> padded.contains(" " + term + " ")).findFirst();
        }
    }

    public static final List<Family> ALL = List.of(
            family("Énergie", List.of("Logement"), "edf", "engie", "electricite", "gaz", "enercoop", "ekwateur",
                    "vattenfall", "octopus energy", "mint energie", "ohm energie", "totalenergies electricite",
                    "gaz de bordeaux", "veolia", "suez", "saur", "eau", "grdf", "enedis", "fioul"),
            family("Assurances", List.of(), "gmf", "maaf", "macif", "matmut", "maif", "axa", "allianz", "groupama",
                    "generali", "mma", "direct assurance", "amv", "april", "assurance", "assurances", "pacifica",
                    "cardif", "swiss life", "olivier assurance", "leocare", "luko", "hiscox", "ag2r"),
            family("Santé", List.of(), "pharmacie", "medecin", "docteur", "dentiste", "kine", "laboratoire",
                    "opticien", "optique", "ophtalmo", "hopital", "clinique", "doctolib", "osteopathe", "mutuelle",
                    "mgen", "harmonie", "malakoff", "alan", "cpam", "ameli", "radiologie"),
            family("Abonnements", List.of("Télécoms"), "orange", "sosh", "sfr", "red by sfr", "bouygues",
                    "bouygues telecom", "free", "free mobile", "freebox", "netflix", "spotify", "deezer", "disney",
                    "canal", "amazon prime", "prime video", "youtube", "icloud", "molotov", "apple com bill"),
            family("Courses", List.of(), "intermarche", "carrefour", "lidl", "leclerc", "auchan", "picard",
                    "franprix", "monoprix", "aldi", "super u", "hyper u", "systeme u", "u express", "netto", "cora",
                    "grand frais", "biocoop", "naturalia", "la vie claire", "carrefour market", "carrefour city",
                    "leader price", "boulangerie"),
            family("Carburant", List.of("Transport"), "total", "totalenergies", "esso", "shell", "bp", "avia",
                    "carburant", "station service", "dyneff", "agip", "intermarche carburant", "leclerc carburant"),
            family("Transport", List.of(), "sncf", "sncf connect", "autoroutes", "autoroute", "peage", "vinci",
                    "sanef", "aprr", "asf", "cofiroute", "parking", "indigo", "ratp", "navigo", "uber", "bolt",
                    "ulys", "bip go", "tcl", "lepilote", "blablacar", "trainline", "ouigo"),
            family("Impôts", List.of("Impôts et taxes"), "dgfip", "impots", "impot", "tresor public",
                    "finances publiques", "taxe fonciere", "taxe habitation", "ants", "amende", "amendes"),
            family("Banque", List.of("Frais bancaires"), "frais", "cotisation", "cotis", "agios", "commission",
                    "frais bancaires", "interets debiteurs"),
            family("Restaurants", List.of(), "restaurant", "mcdonald", "mcdonalds", "mc donald", "burger", "kfc",
                    "pizza", "pizzeria", "sushi", "brasserie", "deliveroo", "uber eats", "bistrot", "creperie",
                    "kebab", "o tacos", "starbucks"),
            family("Bricolage", List.of(), "leroy merlin", "castorama", "brico", "bricomarche", "bricorama",
                    "bricolage", "brico depot", "weldom", "gedimat", "point p", "mr bricolage"),
            family("Animaux", List.of(), "animalerie", "maxi zoo", "zooplus", "zoomalia", "veterinaire", "croquettes",
                    "animalis", "tom co"),
            family("Sport", List.of(), "decathlon", "intersport", "go sport", "sport", "basic fit", "fitness",
                    "keepcool", "piscine", "neoness", "salle de sport"),
            family("Enfants", List.of(), "creche", "nounou", "pajemploi", "cantine", "jouet", "jouets", "king jouet",
                    "vertbaudet", "cyrillus", "orchestra", "la grande recre", "picwictoys", "okaidi", "jacadi"),
            family("Voyages", List.of(), "airbnb", "booking", "hotel", "air france", "easyjet", "ryanair",
                    "transavia", "camping", "vueling", "flixbus", "expedia"),
            family("Vêtements", List.of(), "zara", "h m", "kiabi", "celio", "jules", "uniqlo", "primark", "vinted",
                    "zalando", "la halle", "bershka", "promod", "gemo", "eram", "courir", "foot locker", "chaussures"),
            family("Informatique", List.of(), "ldlc", "boulanger", "fnac", "darty", "materiel net", "apple",
                    "steam", "rue du commerce", "grosbill", "topachat", "ovh"));

    private CategoryFamilies() {
    }

    private static Family family(String name, List<String> otherNames, String... terms) {
        var names = new ArrayList<String>();
        names.add(name);
        names.addAll(otherNames);
        return new Family(name, List.copyOf(names), List.of(terms));
    }

    /** Familles qui reconnaissent ce commerçant, dans l'ordre du dictionnaire. */
    public static List<Family> matching(String merchantKey) {
        if (merchantKey == null || merchantKey.isBlank()) {
            return List.of();
        }
        return ALL.stream().filter(family -> family.matchedTerm(merchantKey).isPresent()).toList();
    }

    /** Famille du commerçant, s'il en reconnaît une (la première de la liste l'emporte). */
    public static Optional<Family> of(String merchantKey) {
        return matching(merchantKey).stream().findFirst();
    }

    /** Famille de ce nom (sans tenir compte des majuscules). */
    public static Optional<Family> named(String name) {
        return ALL.stream().filter(family -> family.name().equalsIgnoreCase(name)).findFirst();
    }

    /**
     * Catégorie du foyer de chaque famille : la première de ses noms parmi les catégories actives.
     *
     * @param activeByName catégories actives du foyer, par nom en minuscules
     * @return nom de famille → catégorie ; une famille sans catégorie correspondante n'y figure pas
     */
    public static Map<String, UUID> categoriesFor(Map<String, UUID> activeByName) {
        var result = new HashMap<String, UUID>();
        for (var family : ALL) {
            family.categoryNames().stream()
                    .map(name -> activeByName.get(name.toLowerCase()))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .ifPresent(id -> result.put(family.name(), id));
        }
        return result;
    }
}
