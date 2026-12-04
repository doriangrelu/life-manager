package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Outils communs aux lecteurs de relevés : décodage du texte, montants, empreintes. */
final class StatementText {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");
    private static final int HASH_LENGTH = 32;

    private StatementText() {
    }

    /** UTF-8 s'il est valide, sinon Windows-1252 (encodage des exports bancaires français). */
    static String decode(byte[] content) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
        } catch (CharacterCodingException notUtf8) {
            return new String(content, WINDOWS_1252);
        }
    }

    /** « 1 870,00 », « -17.87 » → centimes ; vide → 0. */
    static long cents(String amount) {
        var text = amount == null ? "" : amount.replaceAll("[\\s\\u00A0\\u202F€]", "").replace(',', '.');
        if (text.isEmpty()) {
            return 0;
        }
        try {
            return new BigDecimal(text).movePointRight(2).longValueExact();
        } catch (ArithmeticException | NumberFormatException invalid) {
            throw new InvalidValueException("Montant illisible dans le relevé : " + amount);
        }
    }

    /** Empreinte courte et stable (SHA-256 tronqué). */
    static String hash(String text) {
        try {
            var digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, HASH_LENGTH);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
