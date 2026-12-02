package de.htwberlin.dbtech.aufgaben.ue03;

/*
  @author Ingo Classen
 */

import de.htwberlin.dbtech.exceptions.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;

/**
 * VersicherungJdbc
 */
public class VersicherungService implements IVersicherungService {
    private static final Logger L = LoggerFactory.getLogger(VersicherungService.class);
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
    public void createDeckung(Integer vertragsId, Integer deckungsartId, BigDecimal deckungsbetrag) {
        L.info("vertragsId: " + vertragsId);
        L.info("deckungsartId: " + deckungsartId);
        L.info("deckungsbetrag: " + deckungsbetrag);
        L.info("ende");

        if(!exisVer(vertragsId)){
            L.error("Der Vertrag existiert nicht");
            throw new VertragExistiertNichtException(vertragsId);
        }
        if(!exisDeckA(deckungsartId)){
            L.error("Diese Deckungsart existiert nicht");
            throw new DeckungsartExistiertNichtException(deckungsartId);
        }
        if(!passtDeckA(deckungsartId, vertragsId)){
            throw new DeckungsartPasstNichtZuProduktException(deckungsartId, vertragsId);
        }
        if(gueltidDeckB(deckungsartId, deckungsbetrag) == null){
            throw new UngueltigerDeckungsbetragException(deckungsbetrag);
        }
        if(!hatPreisDeckB(gueltidDeckB(deckungsartId, deckungsbetrag))){
            throw new DeckungspreisNichtVorhandenException(deckungsbetrag);
        }
        if(!gueltigDp(gueltidDeckB(deckungsartId, deckungsbetrag))){
            throw new DeckungspreisNichtVorhandenException(deckungsbetrag);
        }
        if (!checkRegel(vertragsId, deckungsbetrag, deckungsartId)) {
            throw new DeckungsartNichtRegelkonformException(deckungsartId);
        }
        try(PreparedStatement p = useConnection().prepareStatement("INSERT INTO DECKUNG (VERTRAG_FK, DECKUNGSART_FK, DECKUNGSBETRAG) VALUES(?,?,?) ")){
            p.setInt(1, vertragsId);
            p.setInt(2, deckungsartId);
            p.setBigDecimal(3, deckungsbetrag);

            int i = p.executeUpdate();

        }catch (SQLException e){
            L.error("SQL");
            throw new DataException(e);
        }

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
    private boolean exisDeckA(Integer id) {
        L.info("id: " + id);
        try (PreparedStatement p = useConnection().prepareStatement("Select Id From Deckungsart WHERE ID = ?")) {
            p.setInt(1, id);
            ResultSet rs = p.executeQuery();
            L.info("ende");
            if (rs.next()) {
                return true;
            } else {
                return false;
            }
        } catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
    }

    private boolean passtDeckA(Integer deckungsart_id, Integer vertrag_id ){
        L.info("Deckungsart-ID: " + deckungsart_id);
        L.info("Vertrag_ID: " + vertrag_id);


        try (PreparedStatement p = useConnection().prepareStatement("Select V.id\n" +
                "from vertrag v\n" +
                "join deckungsart da on v.produkt_fk = da.produkt_fk\n" +
                "Where da.id = ? AND v.id = ?"))
        {
            p.setInt(1, deckungsart_id);
            p.setInt(2, vertrag_id);
            ResultSet rs = p.executeQuery();
            L.info("ende");
            if (rs.next()){
                return true;
            }else {
                return false;
            }
        }catch (SQLException e){
            L.error("SQL", e);
            throw new DataException(e);
        }
    }

    private Integer gueltidDeckB(Integer deckungsart_id, BigDecimal deckungsbetrag ) {
        L.info("Deckungsart-ID: " + deckungsart_id);
        L.info("Deckungsbetrag: " + deckungsbetrag);
        int dbId = 0;

        try (PreparedStatement p = useConnection().prepareStatement("select db.id\n" +
                "from deckungsbetrag db\n" +
                "join deckungsart da on da.id = db.deckungsart_fk\n" +
                "where db.deckungsart_fk = ? AND db.deckungsbetrag = ?;")) {
            p.setInt(1, deckungsart_id);
            p.setBigDecimal(2, deckungsbetrag);
            ResultSet rs = p.executeQuery();
            L.info("ende");
            if (rs.next()) {
                return rs.getInt("id");
            } else {
                return null;
            }
        } catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
    }

    private boolean hatPreisDeckB (Integer deckungsbetrag_id){
        L.info("Deckungsart-ID: " + deckungsbetrag_id);

        try (PreparedStatement p = useConnection().prepareStatement("select dp.id\n " +
                "from deckungspreis dp\n " +
                "join deckungsbetrag db on dp.deckungsbetrag_fk = db.id\n " +
                "where db.id = ?; ")) {
            p.setInt(1, deckungsbetrag_id);
            ResultSet rs = p.executeQuery();
            L.info("ende");
            if (rs.next()) {
                return true;
            } else {
                return false;
            }
        } catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
    }


    private boolean gueltigDp(Integer deckungsbetrag_id){
        L.info("Deckungsart-ID: " + deckungsbetrag_id);

        try (PreparedStatement p = useConnection().prepareStatement("select v.id, v.versicherungsbeginn, dp.gueltig_bis\n" +
                "from vertrag v\n" +
                "join deckungsart da on da.produkt_fk = v.produkt_fk\n" +
                "join deckungsbetrag db on da.id = db.deckungsart_fk\n" +
                "join deckungspreis dp on db.id = dp.deckungsbetrag_fk\n" +
                "Where v.versicherungsbeginn Between dp.gueltig_von AND dp.gueltig_bis\n" +
                "AND db.id = ?;")) {
            p.setInt(1, deckungsbetrag_id);
            ResultSet rs = p.executeQuery();
            L.info("ende");
            if (rs.next()) {
                return true;
            } else {
                return false;
            }
        } catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
    }
    private boolean trifftZu(String regel, BigDecimal wert){
        if (regel == null || regel.equals("- -")) {
            return true;
        }
        String[] op = regel.split(" ");
        String operator = op[0]; // so bekommen wir nur den Operator aus der Regel (>18)
        BigDecimal wertR = new BigDecimal(op[1]); // damit wir auch den wert aus der Regel haben

        switch (operator) {
            case "=":  return wert.compareTo(wertR) == 0;
            case "!=": return wert.compareTo(wertR) != 0;
            case "<":  return wert.compareTo(wertR) < 0;
            case "<=": return wert.compareTo(wertR) <= 0;
            case ">":  return wert.compareTo(wertR) > 0;
            case ">=": return wert.compareTo(wertR) >= 0;
            default:   throw new IllegalArgumentException(operator);
        }
    }

    public boolean checkRegel(Integer vertragsId,BigDecimal deckungsbetrag, Integer deckungsartId ) {
        L.info("start");
        int alter = 0;
        try (PreparedStatement s = useConnection().prepareStatement(
                "Select k.Geburtsdatum, v.VERSICHERUNGSBEGINN\n" +
                        "From Vertrag v\n" +
                        "Join Kunde k ON k.ID = v.Kunde_FK\n" +
                        "WHere v.ID=?")) {
            s.setInt(1, vertragsId);
            ResultSet rs = s.executeQuery();
            if (rs.next()){
                LocalDate geb = rs.getDate("GEBURTSDATUM").toLocalDate();
                LocalDate beg = rs.getDate("Versicherungsbeginn").toLocalDate();
                alter = beg.getYear() - geb.getYear();
            }


        } catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
        try(PreparedStatement s = useConnection().prepareStatement("SELECT R_betrag, R_alter FROM ABLEHNUNGSREGEL WHERE DECKUNGSART_FK =? ")){
            s.setInt(1, deckungsartId);
            ResultSet rs = s.executeQuery();
            while (rs.next()){
                String bet = rs.getString("R_betrag");
                String alt = rs.getString("R_alter");
                if (trifftZu(bet, deckungsbetrag) && trifftZu(alt, BigDecimal.valueOf(alter))){
                    return false;
                }

            }
        }catch (SQLException e) {
            L.error("SQL", e);
            throw new DataException(e);
        }
        return true;
    }


}