package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

/**
 * Nettoyage des libellés bancaires : nom lisible du marchand et clé des règles de catégorie.
 * Exemples : « X1157 DAC JACRIGE VENELLES 01/12 - Jacrige » → « Jacrige » ;
 * « X1157 PAYPAL *SPOTIFY*P49B 26/11 - PayPal » → « SPOTIFY » ; « ORANGE SA-ORANGE - Orange - Votre… » → « Orange ».
 */
public final class BankLabels {

    private static final int MAX_LABEL = 140;
    private static final int MAX_KEY = 60;
    private static final String SEPARATOR = " - ";
    private static final int MIN_NAME = 3;

    private BankLabels() {
    }

    /** Nom lisible tiré de la ligne de détail (celle qui suit le type d'opération). */
    public static String merchant(OperationKind kind, String detail) {
        var text = detail == null ? "" : detail.strip();
        var parts = text.split(SEPARATOR);
        var name = switch (kind) {
            case CARD -> cardName(parts);
            // Avoir « CARTE X1157 PAYPAL *LIDL S 01/11 » : le nom du commerçant remboursé.
            case REFUND -> cardName(new String[] {parts[0].replaceFirst("(?i)^CARTE\\s+", "")});
            // Prélèvement « CRÉANCIER - Nom - Référence », virement reçu « BANQUE DU PAYEUR - Motif » : la 2e partie,
            // sauf si elle a moins de 3 lettres (« C ») : le créancier est alors plus parlant.
            case DIRECT_DEBIT, TRANSFER_IN -> parts.length > 1 && letters(parts[1]) >= MIN_NAME ? parts[1] : parts[0];
            default -> parts[0];
        };
        var clean = name.replaceAll("\\s+", " ").strip();
        return clean.isEmpty() ? text : truncate(clean, MAX_LABEL);
    }

    /** Clé de règle : minuscules, sans accents, sans chiffres ni ponctuation. */
    public static String key(String merchant) {
        var plain = OperationKind.plain(merchant).replaceAll("[^a-z ]", " ").replaceAll("\\s+", " ").strip();
        return truncate(plain, MAX_KEY);
    }

    // Paiement par carte : le nom ajouté par la banque (« … - Intermarché ») s'il en est un vrai, sinon le libellé brut
    // sans numéro de carte ni date ; « PAYPAL *SPOTIFY*… » donne « SPOTIFY ».
    private static String cardName(String[] parts) {
        var raw = parts[0].replaceFirst("^X\\d{4}\\s+", "").replaceFirst("\\s+\\d{2}/\\d{2}$", "").strip();
        var viaPaypal = raw.toUpperCase().startsWith("PAYPAL *");
        if (viaPaypal) {
            return raw.substring("PAYPAL *".length()).split("[*]")[0].replaceAll("\\s+\\S*\\d\\S*$", "");
        }
        var enriched = parts.length > 1 ? parts[parts.length - 1].strip() : "";
        return enriched.isEmpty() || "paypal".equalsIgnoreCase(enriched) ? raw : enriched;
    }

    private static long letters(String text) {
        return text.chars().filter(Character::isLetter).count();
    }

    private static String truncate(String text, int max) {
        return text.length() > max ? text.substring(0, max).strip() : text;
    }
}
