package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;

/**
 * Classe d'un coup les dépenses importées d'un commerçant restées en « Autre », et retient la règle pour les imports
 * suivants ; renvoie le nombre de dépenses reclassées.
 */
public interface ClassifyMerchant {

    int classify(ClassifyMerchantCommand command);
}
