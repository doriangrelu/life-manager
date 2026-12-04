package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

import java.nio.charset.Charset;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Relevés fictifs au format des exports de la banque (Windows-1252). */
class StatementParsersTest {

    private static final Charset CP1252 = Charset.forName("windows-1252");
    private final StatementReaderAdapter reader = new StatementReaderAdapter();

    static final String OFX = """
            OFXHEADER:100
            DATA:OFXSGML
            VERSION:102
            CHARSET:1252
            <OFX>
            <BANKMSGSRSV1><STMTTRNRS><STMTRS>
            <BANKACCTFROM>
            <ACCTID>99999999999
            </BANKACCTFROM>
            <BANKTRANLIST>
            <STMTTRN>
            <TRNTYPE>OTHER
            <DTPOSTED>20261103
            <TRNAMT>-17.87
            <FITID>1000000000001
            <NAME>X9999 DELVIL SA VENELLES 02/11
            <MEMO>Paiement par carte X9999 DELVIL SA VENELLES 02/11
            </STMTTRN>
            <STMTTRN>
            <TRNTYPE>OTHER
            <DTPOSTED>20261101
            <TRNAMT>-24.99
            <FITID>1000000000002
            <NAME>GC RE SPORTCLUB - Sportclub
            <MEMO>Prélèvement GC RE SPORTCLUB REF ;FR00ZZZ ;D-123
            </STMTTRN>
            <STMTTRN>
            <TRNTYPE>OTHER
            <DTPOSTED>20261025
            <TRNAMT>3062.72
            <FITID>1000000000003
            <NAME>EMPLOYEUR SALAIRES 10 2026
            <MEMO>Virement en votre faveur EMPLOYEUR SALAIRES 10 2026
            </STMTTRN>
            </BANKTRANLIST>
            </STMTRS></STMTTRNRS></BANKMSGSRSV1>
            </OFX>
            """;

    static final String CSV = """

            Téléchargement du 04/12/2026;

            JEAN TESTEUR
            Compte de Dépôt carte n° 99999999999;
            Solde au 04/12/2026 1 304,73 €

            Liste des opérations du compte entre le 01/11/2026 et le 04/12/2026;

            Date d'opération;Libellé;Débit euros;Crédit euros;
            03/11/2026;"Paiement par carte
            X9999 DELVIL SA VENELLES   02/11 - Intermarché


            ";17,87;;
            02/11/2026;"Paiement par carte
            X9999 CAFE DU COIN 01/11
            ";2,00;;
            02/11/2026;"Paiement par carte
            X9999 CAFE DU COIN 01/11
            ";2,00;;
            01/11/2026;"Virement émis
            WEB M.OU MME TESTEUR JEAN

            ";1 870,00;;
            30/10/2026;"Paiement par carte
            X9999 PAYPAL *SPOTIFY*P49B 29/10 - PayPal
            ";21,24;;
            25/10/2026;"Virement en votre faveur
            EMPLOYEUR - Salaires 10 2026
            ";;3 062,72;
            """;

    @Test
    void reads_an_ofx_statement_with_bank_identifiers() {
        var lines = reader.read(OFX.getBytes(CP1252));

        assertThat(lines).extracting(BankLine::amountCents).containsExactly(-1787L, -2499L, 306272L);
        assertThat(lines).extracting(BankLine::kind)
                .containsExactly(OperationKind.CARD, OperationKind.DIRECT_DEBIT, OperationKind.TRANSFER_IN);
        assertThat(lines).extracting(BankLine::label).startsWith("DELVIL SA VENELLES", "Sportclub");
        assertThat(lines.getFirst().date()).isEqualTo(LocalDate.of(2026, 11, 3));
        assertThat(lines.getFirst().fingerprint()).startsWith("ofx:").endsWith(":1000000000001");
        // Même relevé relu : mêmes empreintes (idempotence).
        assertThat(reader.read(OFX.getBytes(CP1252))).extracting(BankLine::fingerprint)
                .isEqualTo(lines.stream().map(BankLine::fingerprint).toList());
    }

    @Test
    void reads_the_bank_csv_with_multiline_labels_and_same_day_twins() {
        List<BankLine> lines = reader.read(CSV.getBytes(CP1252));

        assertThat(lines).hasSize(6);
        assertThat(lines).extracting(BankLine::label)
                .containsExactly("Intermarché", "CAFE DU COIN", "CAFE DU COIN", "WEB M.OU MME TESTEUR JEAN",
                        "SPOTIFY", "Salaires 10 2026");
        assertThat(lines).extracting(BankLine::amountCents)
                .containsExactly(-1787L, -200L, -200L, -187000L, -2124L, 306272L);
        assertThat(lines.get(0).merchantKey()).isEqualTo("intermarche");
        // Deux cafés identiques le même jour : deux opérations distinctes, stables d'un import à l'autre.
        assertThat(lines.get(1).fingerprint()).isNotEqualTo(lines.get(2).fingerprint());
        assertThat(reader.read(CSV.getBytes(CP1252))).extracting(BankLine::fingerprint)
                .isEqualTo(lines.stream().map(BankLine::fingerprint).toList());
    }

    @Test
    void refuses_an_unknown_file() {
        assertThatThrownBy(() -> reader.read("bonjour".getBytes(CP1252))).isInstanceOf(InvalidValueException.class);
    }
}
