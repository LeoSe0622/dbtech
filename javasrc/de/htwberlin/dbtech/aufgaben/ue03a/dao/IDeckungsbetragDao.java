package de.htwberlin.dbtech.aufgaben.ue03a.dao;

import java.math.BigDecimal;

public interface IDeckungsbetragDao {
    /** @return die ID des Deckungsbetrags oder null, wenn der Betrag fuer die Deckungsart nicht angeboten wird. */
    Integer findId(Integer deckungsartId, BigDecimal deckungsbetrag);
}
