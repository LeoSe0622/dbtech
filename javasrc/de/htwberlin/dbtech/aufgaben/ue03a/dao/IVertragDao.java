package de.htwberlin.dbtech.aufgaben.ue03a.dao;

public interface IVertragDao {
    /** @return den Vertrag oder null, wenn es keinen Vertrag mit dieser ID gibt. */
    Vertrag findById(Integer vertragsId);
}
