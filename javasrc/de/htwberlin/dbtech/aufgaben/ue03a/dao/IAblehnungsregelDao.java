package de.htwberlin.dbtech.aufgaben.ue03a.dao;

import java.util.List;

public interface IAblehnungsregelDao {
    List<Ablehnungsregel> findByDeckungsartId(Integer deckungsartId);
}
