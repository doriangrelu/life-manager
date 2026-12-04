package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.text.Normalizer;
import java.util.Locale;

/** Type d'une opération bancaire, lu au début de son libellé (« Paiement par carte », « Prélèvement »…). */
public enum OperationKind {
    CARD, DIRECT_DEBIT, TRANSFER_OUT, TRANSFER_IN, WITHDRAWAL, CHEQUE, REFUND, FEE, SAVING, OTHER;

    /** Retrouve le type à partir du début du libellé de la banque ; {@link #OTHER} s'il est inconnu. */
    public static OperationKind fromLabel(String label) {
        var text = plain(label);
        if (text.startsWith("paiement par carte")) {
            return CARD;
        }
        if (text.startsWith("prelevement")) {
            return DIRECT_DEBIT;
        }
        if (text.startsWith("virement emis")) {
            return TRANSFER_OUT;
        }
        if (text.startsWith("virement en votre faveur")) {
            return TRANSFER_IN;
        }
        return other(text);
    }

    private static OperationKind other(String text) {
        if (text.startsWith("retrait")) {
            return WITHDRAWAL;
        }
        if (text.startsWith("cheque")) {
            return CHEQUE;
        }
        if (text.startsWith("avoir")) {
            return REFUND;
        }
        if (text.startsWith("cotisation") || text.startsWith("frais")) {
            return FEE;
        }
        return text.startsWith("souscription") ? SAVING : OTHER;
    }

    /** Texte en minuscules, sans accents ni espaces superflus. */
    public static String plain(String text) {
        var decomposed = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }
}
