package io.github.doriangrelu.lifemanager.budget.application.port.out;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;

import java.util.List;

/** Lecture d'un relevé bancaire (OFX ou CSV de la banque), en mémoire : le fichier n'est jamais conservé. */
public interface StatementReader {

    /**
     * @throws io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException si le format n'est
     *                                                                                          pas reconnu
     */
    List<BankLine> read(byte[] content);
}
