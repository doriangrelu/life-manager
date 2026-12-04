package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

/**
 * Familles ajoutées en v0.20.0 après recherches sur les enseignes et organismes français (logement, dons,
 * scolarité, location de matériel, loisirs, jeux d'argent, tabac et presse, poste). Même format que
 * {@link FamilyDictionary} : nom, noms voisins de catégorie, enseignes (indice fort), mots génériques (faible).
 */
final class MoreFamilies {

    static final String[][] ROWS = {
            {"Logement", "Loyer, Habitation, Maison, Charges",
                    "foncia, nexity, citya, orpi, century, laforet, guy hoquet, square habitat, nestenn, "
                            + "stephane plaza immobilier, era immobilier, immo de france, sergic, oralia, "
                            + "loiselet daigremont, cdc habitat, vilogia, icf habitat, paris habitat, "
                            + "immobiliere f, in li, logirep, seqens, habitat et humanisme, action logement, "
                            + "batigere, alliade, erilia, opac, gestion locative",
                    "loyer, loyers, syndic, copropriete, charges locatives, bailleur, hlm, agence immobiliere, "
                            + "residence, logement"},
            {"Dons", "Associations, Solidarité, Solidarite, Dons et cadeaux",
                    "restos du coeur, restaurants du coeur, afm telethon, telethon, secours catholique, "
                            + "croix rouge, medecins sans frontieres, msf, unicef, ligue contre le cancer, "
                            + "action contre la faim, medecins du monde, secours populaire, refuge spa, "
                            + "fondation abbe pierre, emmaus, wwf, greenpeace, amnesty, handicap international, "
                            + "humanite inclusion, fondation de france, institut pasteur, institut curie, "
                            + "sidaction, apprentis d auteuil, petits freres des pauvres, helloasso, "
                            + "fondation pour la recherche medicale, banque alimentaire, la cimade, "
                            + "sos villages d enfants, plan international, care france, oxfam",
                    "don, dons, association, fondation, solidarite"},
            {"Scolarité", "Scolarite, Éducation, Education, École, Ecole, Études, Etudes, Enfants",
                    "cned, acadomia, completude, anacours, kumon, superprof, crous, cvec, campus france, "
                            + "domicours, cours legendre, nomad education, schoolmouv, educlever",
                    "universite, faculte, scolarite, frais de scolarite, soutien scolaire, cours particuliers, "
                            + "periscolaire, inscription scolaire, auto ecole, permis de conduire"},
            {"Location de matériel", "Location, Bricolage, Travaux, Maison",
                    "kiloutou, loxam, salti, fraikin, rent and drop, hertz vans, location leroy merlin, "
                            + "loueur materiel, bossard location",
                    "location materiel, location outillage, location benne, location remorque, "
                            + "location utilitaire"},
            {"Loisirs", "Sorties, Culture, Divertissement, Vacances",
                    "ugc, pathe, gaumont, pathe gaumont, mk2, cgr, kinepolis, megarama, cine, ticketmaster, "
                            + "fnac spectacles, see tickets, digitick, weezevent, billetreduc, disneyland, "
                            + "disneyland paris, parc asterix, puy du fou, futuroscope, europa park, "
                            + "walibi, aquaboulevard, laser game, koezio, "
                            + "librairie gibert, gibert joseph, decitre, furet du nord, mollat, "
                            + "fnac billetterie",
                    "cinema, theatre, concert, musee, spectacle, billetterie, bowling, escape game, "
                            + "parc d attractions, zoo, librairie, festival, karting, patinoire"},
            {"Jeux d'argent", "Jeux, Loisirs",
                    "fdj, francaise des jeux, pmu, betclic, winamax, unibet, parions sport, zebet, "
                            + "pokerstars, barriere casino, partouche",
                    "loterie, casino, paris sportifs"},
            {"Tabac et presse", "Tabac, Presse, Divers",
                    "relay, maison de la presse, mag presse, tabac presse",
                    "tabac, bureau de tabac, presse, journaux"},
            {"Poste", "Courrier, Divers, Administration",
                    "la poste, laposte, colissimo, chronopost, mondial relay, relais colis, ups, dhl, fedex, "
                            + "dpd, gls",
                    "affranchissement, timbres, colis, courrier"},
    };

    private MoreFamilies() {
    }
}
