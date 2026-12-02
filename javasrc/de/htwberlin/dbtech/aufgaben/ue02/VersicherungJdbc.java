package de.htwberlin.dbtech.aufgaben.ue02;


/*
  @author Ingo Classen
 */

import de.htwberlin.dbtech.exceptions.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * VersicherungJdbc
 */
public class VersicherungJdbc implements IVersicherungJdbc {
    private static final Logger L = LoggerFactory.getLogger(VersicherungJdbc.class);
    private Connection connection;

    @Override
    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    @SuppressWarnings("unused")
    private Connection useConnection() {
        if (connection == null) {
            throw new DataException("Connection not set");
        }
        return connection;
    }
    @Override
    public List<String> kurzBezProdukte() {
        L.info("start");
        String sql = "Select KurzBez From Produkt ORDER BY ID";
        List<String> S = new ArrayList<>();
        try (Statement c = useConnection().createStatement()) {
            try (ResultSet rs = c.executeQuery(sql)) {
                while (rs.next()) {
                    String KurzBez = rs.getString("KurzBez");
                    S.add(KurzBez);

                }
                L.info("ende");

            }
        } catch (SQLException e) {
            L.error("SQL");
            throw new DataException(e);
        }
        return S;
    }

    @Override
    public Kunde findKundeById(Integer id) {
        L.info("id: " + id);

        String sql = "Select Id, Name, Geburtsdatum From Kunde WHERE Id=?";
        try (PreparedStatement s = useConnection().prepareStatement(sql)) {
            s.setInt(1, id);
            try (ResultSet rs = s.executeQuery()) {
                Kunde k = new Kunde();
                if (rs.next()) {
                   String name = rs.getString("name");
                    Integer ie = rs.getInt("id");
                    LocalDate lo = rs.getDate("geburtsdatum").toLocalDate();
                if (ie.equals(id)){
                    k.setId(ie);
                    k.setGeburtsdatum(lo);

                    k.setName(name);
                    L.info("ende");
                    return k;

                }
            } else{
                throw new KundeExistiertNichtException(id);
            }}
        } catch (SQLException e) {
            L.error("SQL");
            throw new DataException(e);
        }

        return null;
    }

    private boolean exisVer(Integer id){
        L.info("id: " + id);
        try (PreparedStatement s = useConnection().prepareStatement("SELECT id FROM VERTRAG WHERE ID = ?")) {
            s.setInt(1, id);
            ResultSet rs = s.executeQuery();
            if (rs.next()) {
             return true;
            }else {
                return false;
            }
        }catch (SQLException e){
            L.error("SQL");
            throw new DataException(e);
        }
    }
    private boolean prodExis(Integer produktId){
        L.info("id: " + produktId);
        try (PreparedStatement p = useConnection().prepareStatement("Select Id From PRODUKT WHERE ID = ?")){
        p.setInt(1, produktId);
        ResultSet rs = p.executeQuery();
            L.info("ende");
        if (rs.next()){
            return true;
        }else {
            return false;
        }
        }catch (SQLException e){
            L.error("SQL");
            throw new DataException(e);
        }
    }

    private boolean kundeExis(Integer kundenId){
        L.info("id: " + kundenId);
        try(PreparedStatement ps = useConnection().prepareStatement("Select ID FROM KUNDE WHERE ID=?")){
            ps.setInt(1,kundenId);
            ResultSet rs = ps.executeQuery();
            L.info("ende");
            if (rs.next()){
                return true;
            }else {
                return false;
            }
        }catch (SQLException e){
            L.error("SQL");
            throw new DataException();
        }
    }
    @Override
    public void createVertrag(Integer id, Integer produktId, Integer kundenId, LocalDate versicherungsbeginn) {
        L.info("start");
        L.info("id: " + id);
        L.info("produktId: " + produktId);
        L.info("kundenId: " + kundenId);
        L.info("versicherungsbeginn: " + versicherungsbeginn);

        if (!versicherungsbeginn.isBefore(LocalDate.now())){
            if (exisVer(id)){
                L.error("Vertrag existiert schon");
                throw new VertragExistiertBereitsException(id);
            }
            if (!prodExis(produktId)) {
                L.error("Produkt existiert nicht");
                throw new ProduktExistiertNichtException(produktId);
            }
            if (!kundeExis(kundenId)){
                L.error("Kunde existiert nicht");
                throw new KundeExistiertNichtException(kundenId);
            }
        try(PreparedStatement p = useConnection().prepareStatement("INSERT INTO VERTRAG (ID, PRODUKT_FK,KUNDE_FK, VERSICHERUNGSBEGINN, VERSICHERUNGSENDE) VALUES(?,?,?,?,? ) ")){
            p.setInt(1, id);
            p.setInt(2, produktId);
            p.setInt(3, kundenId);
            p.setObject(4, versicherungsbeginn);
            p.setObject(5, versicherungsbeginn.plusYears(1).minusDays(1)); //Google Suche

            int i = p.executeUpdate();

        }catch (SQLException e){
            L.error("SQL");
            throw new DataException(e);
        }}else {
            L.error("Das Datum liegt in der Vergangenheit");
            throw new DatumInVergangenheitException(versicherungsbeginn);
        }
        L.info("ende");
    }

    @Override
    public BigDecimal calcMonatsrate(Integer vertragsId) {
        L.info("vertragsId: " + vertragsId);
        if (!exisVer(vertragsId)) {
            throw new VertragExistiertNichtException(vertragsId);
        }
        try (PreparedStatement p = useConnection().prepareStatement("SELECT SUM(dp.PREIS) AS RATE "
                + "FROM VERTRAG v "
                + "JOIN DECKUNG d ON d.VERTRAG_FK = v.ID "
                + "JOIN DECKUNGSBETRAG db ON db.DECKUNGSART_FK = d.DECKUNGSART_FK "
                + "AND db.DECKUNGSBETRAG = d.DECKUNGSBETRAG "
                + "JOIN DECKUNGSPREIS dp  ON dp.DECKUNGSBETRAG_FK = db.ID "
                + "WHERE v.ID = ? "
                + "  AND v.VERSICHERUNGSBEGINN BETWEEN dp.GUELTIG_VON AND dp.GUELTIG_BIS")) {
            p.setInt(1, vertragsId);
            try (ResultSet rs = p.executeQuery()) {
                while(rs.next()){
                    BigDecimal rate = rs.getBigDecimal("RATE"); // Googlesuche
                    if (rate==null){
                        rate= BigDecimal.valueOf(0);
                        return rate;
                    }
                    L.info("ende");
                    return rate;
                }


            }
        } catch (SQLException e) {
            L.error("SQL");
            throw new DataException("Fehler bei der Ratenberechnung für Vertrag " + vertragsId, e);
        }L.info("ende");
        return null;
    }

}