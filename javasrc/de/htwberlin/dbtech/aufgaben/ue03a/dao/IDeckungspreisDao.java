package de.htwberlin.dbtech.aufgaben.ue03a.dao;

import java.time.LocalDate;

public interface IDeckungspreisDao {
    /** @return true, wenn es fuer den Deckungsbetrag einen Preis gibt, der am Stichtag gilt. */
    boolean existiertPreis(Integer deckungsbetragId, LocalDate stichtag);
}
