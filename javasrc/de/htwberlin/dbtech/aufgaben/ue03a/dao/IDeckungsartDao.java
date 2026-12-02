package de.htwberlin.dbtech.aufgaben.ue03a.dao;

public interface IDeckungsartDao {
    /** @return die Produkt-ID der Deckungsart oder null, wenn die Deckungsart nicht existiert. */
    Integer findProduktId(Integer deckungsartId);
}
