package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import io.github.doriangrelu.lifemanager.budget.application.port.out.StatementReader;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import jakarta.inject.Singleton;

import java.util.List;

/** Reconnaît le format du relevé (OFX ou CSV de la banque) et le lit. */
@Singleton
class StatementReaderAdapter implements StatementReader {

    @Override
    public List<BankLine> read(byte[] content) {
        var text = StatementText.decode(content);
        if (OfxStatementParser.accepts(text)) {
            return OfxStatementParser.parse(text);
        }
        if (CsvStatementParser.accepts(text)) {
            return CsvStatementParser.parse(text);
        }
        throw new InvalidValueException("Format de relevé non reconnu : utilisez l'export OFX ou CSV de la banque");
    }
}
