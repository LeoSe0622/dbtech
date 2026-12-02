package de.htwberlin.dbtech.aufgaben.ue03a.dao;

import java.math.BigDecimal;

public interface IDeckungDao {
    void insert(Integer vertragsId, Integer deckungsartId, BigDecimal deckungsbetrag);
}
