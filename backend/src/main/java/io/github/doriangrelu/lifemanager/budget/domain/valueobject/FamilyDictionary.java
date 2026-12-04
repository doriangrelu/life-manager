package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies.Family;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Données du dictionnaire intégré des familles de dépenses (connaissances de départ), modifiables ici.
 * Pour chaque famille : son nom, les noms voisins de catégorie qui lui conviennent (dans l'ordre de préférence),
 * les enseignes et organismes reconnus (indice fort : « probable »), et des mots génériques (indice faible :
 * « à vérifier »). Termes en minuscules, sans accents ni chiffres ni ponctuation, comme les clés de commerçant
 * (« H&M » → « h m », « E.Leclerc » → « e leclerc »). L'ordre compte : à égalité, la première famille l'emporte.
 */
final class FamilyDictionary {

    private FamilyDictionary() {
    }

    // Une ligne par famille : nom, noms voisins de catégorie, enseignes (indice fort), mots génériques (faible).
    private static final String[][] ROWS = {
                {"Énergie", "Électricité, Energie, Charges, Logement",
                        "edf, engie, enercoop, ekwateur, vattenfall, octopus energy, mint energie, ohm energie, "
                                + "totalenergies electricite, gaz de bordeaux, grdf, enedis, ilek, plum energie, "
                                + "happ e, alpiq, eni gas, sowee, veolia, suez, saur, eau de paris, sources de l odet, "
                                + "butagaz, primagaz, antargaz, proxigaz, dyneff fioul, edf obligation achat",
                        "electricite, gaz, eau, fioul, granules, energie"},
                {"Assurances", "Assurance",
                        "gmf, maaf, macif, matmut, maif, axa, allianz, groupama, generali, mma, direct assurance, amv, "
                                + "april, pacifica, cardif, swiss life, olivier assurance, leocare, luko, hiscox, "
                                + "lovys, acheel, ornikar assurance, euro assurance, mutuelle de poitiers, gan, "
                                + "thelem, smacl, monceau, abeille assurances, aviva, predica, suravenir, "
                                + "credit mutuel assurances, assu, assurance auto, assurance habitation",
                        "assurance, assurances, assureur, sinistre"},
                {"Santé", "Sante, Mutuelle, Médical, Medical",
                        "doctolib, cpam, ameli, mgen, harmonie mutuelle, malakoff humanis, ag2r, alan, apivia, "
                                + "mutuelle generale, mnt, mutualite francaise, ociane, adrea, swisslife sante, "
                                + "krys, afflelou, optical center, atol, grandoptical, generale d optique, "
                                + "audika, amplifon, cerballiance, biogroup, synlab, eurofins biomnis, unilabs",
                        "pharmacie, pharma, medecin, docteur, dr, dentiste, dentaire, orthodontiste, kine, "
                                + "kinesitherapeute, osteopathe, osteo, laboratoire, labo, opticien, optique, "
                                + "ophtalmo, ophtalmologue, dermatologue, pediatre, gyneco, sage femme, infirmier, "
                                + "hopital, clinique, chu, radiologie, imagerie, podologue, psychologue, mutuelle"},
                {"Abonnements", "Télécoms, Telecoms, Internet, Téléphone, Telephone, Abonnement",
                        "orange, sosh, sfr, red by sfr, bouygues, bouygues telecom, b you, free, free mobile, "
                                + "freebox, la poste mobile, nrj mobile, prixtel, coriolis, syma, lebara, lyca, "
                                + "netflix, spotify, deezer, disney, disney plus, canal, canal plus, mycanal, "
                                + "amazon prime, prime video, youtube, youtube premium, icloud, apple music, "
                                + "molotov, ocs, paramount, salto, dazn, bein, rmc sport, crunchyroll, audible, "
                                + "kindle unlimited, google one, google storage, microsoft, dropbox, adobe, "
                                + "nordvpn, playstation network, xbox, nintendo, twitch, patreon, le monde, "
                                + "le figaro, mediapart, cafeyn, apple com bill",
                        "abonnement, forfait, mobile, internet, box, streaming"},
                {"Courses", "Alimentation, Supermarché, Supermarche, Épicerie",
                        "intermarche, carrefour, carrefour market, carrefour city, carrefour contact, lidl, leclerc, "
                                + "e leclerc, auchan, picard, franprix, monoprix, monop, aldi, super u, hyper u, "
                                + "systeme u, u express, magasins u, netto, cora, grand frais, biocoop, naturalia, "
                                + "la vie claire, leader price, casino supermarche, geant casino, spar, vival, "
                                + "proxi, coccinelle, g20, diagonal, colruyt, simply market, bio c bon, "
                                + "marcel et fils, thiriet, metro, promocash, la grande epicerie, chronodrive, "
                                + "houra, la belle vie, epicery, cdiscount drive, leclerc drive, auchan drive, "
                                + "lidl plus, action, noz, gifi, la foir fouille, centrakor, stokomani, maxi bazar",
                        "boulangerie, boulanger patissier, patisserie, boucherie, charcuterie, fromagerie, "
                                + "primeur, poissonnerie, epicerie, superette, marche, supermarche, hypermarche, "
                                + "traiteur, cave, caviste"},
                {"Carburant", "Essence, Voiture, Transport",
                        "total, totalenergies, total access, esso, esso express, shell, bp, avia, dyneff, agip, eni, "
                                + "intermarche carburant, leclerc carburant, carrefour station, auchan carburant, "
                                + "station u, q8, tamoil, ionity, tesla supercharger, freshmile, "
                                + "chargemap, electra, fastned",
                        "carburant, station, station service, essence, gazole, diesel, recharge"},
                {"Transport", "Transports, Voiture, Déplacements, Deplacements",
                        "sncf, sncf connect, tgv, ouigo, trainline, ratp, navigo, idfm, tcl, tisseo, rtm, "
                                + "star rennes, tbm, tag grenoble, lepilote, transpole, ilevia, keolis, transdev, "
                                + "vinci autoroutes, autoroutes, sanef, aprr, asf, cofiroute, escota,"
                                + "ulys, bip go, fulli, uber, bolt, heetch, g7,blablacar, blablacar bus, "
                                + "flixbus, lime, dott, tier, velib, indigo, saemes, effia, onepark, zenpark, "
                                + "parclick, yespark, paybyphone, flowbird, easypark, getaround, leasys, "
                                + "free2move, zity, ada, europcar, hertz, avis, sixt, rent a car",
                        "peage, autoroute, parking, stationnement, taxi, vtc, bus, tram, metro ticket, train"},
                {"Auto", "Entretien auto, Voiture, Véhicule, Vehicule, Transport",
                        "norauto, feu vert, midas, speedy, point s, euromaster, vulco, first stop, carglass, "
                                + "france pare brise, mondial pare brise, dekra, autosur, securitest, "
                                + "autobacs, oscaro, mister auto, roady, eurorepar, ad garage, renault, peugeot, "
                                + "citroen, toyota, volkswagen, dacia, ants",
                        "garage, carrosserie, controle technique, pneus, pneu, vidange, mecanique, depannage, "
                                + "lavage auto, station de lavage"},
                {"Impôts", "Impots, Impôts et taxes, Taxes, Administration",
                        "dgfip, impots gouv, tresor public, finances publiques, drfip, prelevement a la source, "
                                + "taxe fonciere, taxe habitation, urssaf, ants titres, amendes gouv",
                        "impot, impots, taxe, amende, amendes, timbre fiscal, redevance"},
                {"Banque", "Frais bancaires, Banque et frais, Frais",
                        "frais bancaires, interets debiteurs, cotisation carte, cotis carte, offre groupee, "
                                + "frais de tenue de compte, commission d intervention, agios",
                        "frais, cotisation, cotis, commission, agio, interets"},
                {"Restaurants", "Restaurant, Sorties, Restauration",
                        "mcdonald, mcdonalds, mc donald, burger king, kfc, quick, subway, five guys, o tacos, "
                                + "domino s, dominos, pizza hut, la pataterie, buffalo grill, hippopotamus, "
                                + "courtepaille, flunch, la boucherie, del arte, pitaya, big fernand,"
                                + "brioche doree, la mie caline, columbus cafe, starbucks, pret a manger, "
                                + "sushi shop, planet sushi, deliveroo, uber eats, just eat, frichti, "
                                + "too good to go, sodexo, elior, compass, api restauration",
                        "restaurant, resto, brasserie, bistrot, bistro, pizzeria, pizza, sushi, burger, kebab, "
                                + "creperie, snack, traiteur asiatique, cantine, food, grill"},
                {"Bricolage", "Maison, Travaux, Jardin",
                        "leroy merlin, castorama, brico, bricomarche, bricorama, brico depot, weldom, gedimat, "
                                + "point p, mr bricolage, bricoman, tollens, zolpan, ikea, conforama,"
                                + "maisons du monde, alinea, la redoute interieurs, gamm vert, jardiland, "
                                + "truffaut, botanic, villaverde, cultura maison, but international, darty maison",
                        "bricolage, quincaillerie, jardinerie, meubles, ameublement, decoration, pepiniere"},
                {"Vêtements", "Vetements, Habillement, Shopping, Mode",
                        "zara, h m, kiabi, celio, jules, uniqlo, primark, vinted, zalando, la halle, bershka, "
                                + "promod, gemo, eram, courir, foot locker, pull and bear, stradivarius, mango, "
                                + "c a, camaieu, etam, undiz, jennyfer, pimkie, bonobo, devred, brice, armand thiery, "
                                + "galeries lafayette, printemps, shein, asos, la redoute, tati, petit bateau, "
                                + "sergent major, tape a l oeil, decathlon vetements, chaussea, san marina, "
                                + "andre, minelli, besson, jd sports, snipes",
                        "chaussures, vetements, pret a porter, lingerie, mode"},
                {"Sport", "Sports, Loisirs",
                        "decathlon, intersport, go sport, sport 2000, basic fit, fitness park, keepcool, neoness, "
                                + "l orange bleue, on air fitness, magic form, cmg sports club, ucpa, "
                                + "club med gym, wellness sport club, snowleader, au vieux campeur, ekosport",
                        "sport, sports, fitness, piscine, salle de sport, club, licence, escalade, golf, tennis"},
                {"Enfants", "Enfant, Famille, Éducation, Education",
                        "pajemploi, king jouet, la grande recre, picwictoys, joueclub, toys r us, vertbaudet, "
                                + "cyrillus, orchestra, okaidi, jacadi, du pareil au meme, dpam, aubert, "
                                + "natalys, bebe9, autour de bebe",
                        "creche, nounou, assistante maternelle, garderie, cantine scolaire, ecole, college, "
                                + "lycee, jouet, jouets, puericulture, centre de loisirs"},
                {"Animaux", "Animal, Animaux de compagnie",
                        "maxi zoo, zooplus, zoomalia, animalis, tom co, wanimo, croquetteland, medor et cie",
                        "animalerie, veterinaire, clinique veterinaire, croquettes, toilettage"},
                {"Voyages", "Vacances, Voyage, Loisirs",
                        "airbnb, booking, booking com, hotels com, expedia, lastminute, opodo, edreams, "
                                + "air france, easyjet, ryanair, transavia, vueling, volotea, lufthansa, "
                                + "corsair, air caraibes, brittany ferries, corsica ferries, club med, "
                                + "pierre et vacances, center parcs, belambra, vvf, odalys, huttopia, "
                                + "campings com, accor, ibis, novotel, mercure, b b hotels, campanile, kyriad, "
                                + "premiere classe, best western",
                        "hotel, camping, gite, vacances, aeroport, location saisonniere"},
                {"Informatique", "High tech, High-tech, Électronique, Electronique, Multimédia",
                        "ldlc, boulanger, fnac, darty, materiel net, apple, apple store, steam, rue du commerce, "
                                + "grosbill, topachat, ovh, ionos, o2switch, backmarket, back market, samsung, "
                                + "xiaomi, logitech, epic games, gog com, cultura, micromania",
                        "informatique, ordinateur, high tech, electronique, logiciel"},
                {"Achats en ligne", "E-commerce, Achats, Shopping",
                        "amazon, amazon marketplace, amzn, cdiscount, aliexpress, temu, wish, ebay, "
                                + "leboncoin, rakuten, veepee, showroomprive, vente privee, ventes privees, "
                                + "manomano, wish com, etsy, paypal europe",
                        "commande en ligne, marketplace"},
                {"Beauté", "Beaute, Coiffeur, Soins, Hygiène, Hygiene",
                        "sephora, nocibe, marionnaud, yves rocher, l occitane, kiko, lush, the body shop, "
                                + "franck provost, jean louis david, saint algue, dessange, tchip, camille albane",
                        "coiffeur, coiffure, barbier, esthetique, institut de beaute, onglerie, spa, parfumerie"},
                {"Cadeaux", "Cadeau",
                        "nature et decouvertes, smartbox, wonderbox, interflora, aquarelle, florajet",
                        "fleuriste cadeau, cadeau, cadeaux"},
    };

    static List<Family> families() {
        return Arrays.stream(ROWS).map(row -> family(row[0], row[1], row[2], row[3])).toList();
    }

    private static Family family(String name, String otherNames, String brands, String generic) {
        var names = new ArrayList<String>();
        names.add(name);
        names.addAll(split(otherNames));
        return new Family(name, List.copyOf(names), split(brands), split(generic));
    }

    private static List<String> split(String terms) {
        return Arrays.stream(terms.split(",")).map(String::strip).filter(term -> !term.isEmpty()).toList();
    }
}
