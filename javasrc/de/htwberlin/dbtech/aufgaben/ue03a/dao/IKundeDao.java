package de.htwberlin.dbtech.aufgaben.ue03a.dao;

import java.time.LocalDate;

public interface IKundeDao {
    LocalDate findGeburtsdatum(Integer kundeId);
}
