package implementazionedao;

import dao.SedutaDAO;
import database_connection.ConnessioneDatabase;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Questo è il "braccio operativo" che dialoga con PostgreSQL per tutto ciò che
 * riguarda l'organizzazione delle lauree. Si occupa di creare le sedute,
 * formare le commissioni e recuperare i dati per popolare le tabelle visive del Coordinatore.
 */
public class SedutaPostgresDao implements SedutaDAO {

    // Usiamo queste costanti per i nomi delle colonne. Se un domani cambiamo il nome
    // di una colonna nel database, ci basterà modificarlo qui una sola volta.
    private static final String COL_SSN = "ssn";
    private static final String COL_NOME = "nome";
    private static final String COL_COGNOME = "cognome";

    /**
     * Inserisce una nuova data nel calendario delle lauree.
     * * @param data La data della seduta (usiamo LocalDate, la libreria moderna di Java)
     * @param ora L'orario di inizio
     * @param luogo L'aula o l'edificio
     * @param codice L'identificativo univoco della seduta
     */
    @Override
    public void inserisciSedutaDB(LocalDate data, String ora, String luogo, String codice) throws SQLException {
        String query = "INSERT INTO seduta_laurea (codice, data_seduta, ora, luogo) VALUES (?, ?, ?, ?)";
        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, codice);
            // Il database SQL non capisce il LocalDate di Java, quindi lo "traduciamo"
            // al volo nel vecchio formato java.sql.Date richiesto da JDBC.
            pstmt.setDate(2, java.sql.Date.valueOf(data));
            pstmt.setString(3, ora);
            pstmt.setString(4, luogo);

            pstmt.executeUpdate();
        }
    }

    /**
     * Associa fisicamente un professore alla commissione di una specifica seduta.
     * Va a scrivere nella tabella "di mezzo" (commissione) che collega sedute e docenti.
     */
    @Override
    public void aggiungiDocenteACommissioneDB(String ssnD, String codS) throws SQLException {
        String query = "INSERT INTO commissione (seduta_codice, docente_ssn) VALUES (?, ?)";
        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, codS);
            pstmt.setString(2, ssnD);
            pstmt.executeUpdate();
        }
    }

    /**
     * È il cuore della logica di business del Coordinatore.
     * Impedisce che un docente venga inserito a caso in una commissione.
     * La regola d'oro: il prof deve avere almeno uno studente (con tirocinio e tesi accettati)
     * che si laurea proprio in QUELLA specifica seduta.
     * * @return true se il prof ha i requisiti per partecipare, false altrimenti.
     */
    @Override
    public boolean verificaDocenteValidoPerCommissione(String ssnDocente, String codiceSeduta) throws SQLException {
        // Facciamo una JOIN a 3 vie: partiamo dalla prenotazione, risaliamo alla tesi
        // e infine al tirocinio per capire chi è il relatore.
        String query = "SELECT COUNT(*) FROM prenotazione_laurea pl " +
                "JOIN tesi t ON pl.studente_username = t.studente_username " +
                "JOIN richiesta_tirocinio rt ON t.studente_username = rt.studente_username " +
                "WHERE pl.seduta_codice = ? AND rt.docente_ssn = ? AND t.stato = 'ACCETTATO' AND rt.stato = 'ACCETTATO'";

        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            pstmt.setString(1, codiceSeduta);
            pstmt.setString(2, ssnDocente);

            try (ResultSet rs = pstmt.executeQuery()) {
                // Se la count ci restituisce un numero maggiore di zero, significa
                // che abbiamo trovato almeno un laureando valido per questo prof.
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }

    /**
     * Recupera l'elenco di tutti gli studenti che si sono prenotati a una data seduta,
     * incrociando i dati con la loro tesi per mostrare anche il titolo da discutere.
     */
    @Override
    public List<String[]> getStudentiPerSedutaDB(String codiceSeduta) throws SQLException {
        List<String[]> risultati = new ArrayList<>();
        String query = "SELECT u.matricola, u.nome, u.cognome, t.titolo FROM prenotazione_laurea p JOIN utente u ON p.studente_username = u.username JOIN tesi t ON p.tesi_id = t.id WHERE p.seduta_codice = ?";
        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, codiceSeduta);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    // Impacchettiamo ogni riga in un array di stringhe, che è esattamente
                    // il formato che la JTable della nostra interfaccia grafica si aspetta di ricevere.
                    risultati.add(new String[]{ rs.getString("matricola"), rs.getString(COL_NOME), rs.getString(COL_COGNOME), rs.getString("titolo") });
                }
            }
        }
        return risultati;
    }

    /**
     * Estrae tutte le sedute pianificate per popolare la tabella riassuntiva.
     */
    @Override
    public List<String[]> getSeduteDisponibiliDB() throws SQLException {
        List<String[]> risultati = new ArrayList<>();
        String query = "SELECT codice, data_seduta, ora, luogo FROM seduta_laurea";
        try (Connection conn = ConnessioneDatabase.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                risultati.add(new String[]{ rs.getString("codice"), rs.getDate("data_seduta").toString(), rs.getString("ora"), rs.getString("luogo") });
            }
        }
        return risultati;
    }

    /**
     * Recupera tutto il personale docente (sia i prof normali che i coordinatori).
     * Serve al Coordinatore per avere la lista delle persone reclutabili in commissione.
     */
    @Override
    public List<String[]> getTuttiDocentiDB() throws SQLException {
        List<String[]> risultati = new ArrayList<>();
        // Un trucchetto per evitare bug causati da maiuscole/minuscole sballate nel DB:
        // usiamo UPPER() per forzare il controllo indipendentemente da come è stato scritto "Docente".
        String query = "SELECT ssn, nome, cognome FROM utente WHERE UPPER(ruolo) = 'DOCENTE' OR UPPER(ruolo) = 'COORDINATORE'";
        try (Connection conn = ConnessioneDatabase.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                risultati.add(new String[]{ rs.getString(COL_SSN), rs.getString(COL_NOME), rs.getString(COL_COGNOME) });
            }
        }
        return risultati;
    }

    /**
     * Mostra chi è già stato assegnato alla commissione di una determinata seduta,
     * leggendo la tabella di collegamento.
     */
    @Override
    public List<String[]> getDocentiPerCommissioneDB(String codiceSeduta) throws SQLException {
        List<String[]> risultati = new ArrayList<>();
        String query = "SELECT u.ssn, u.nome, u.cognome FROM commissione c JOIN utente u ON c.docente_ssn = u.ssn WHERE c.seduta_codice = ?";
        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, codiceSeduta);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    risultati.add(new String[]{ rs.getString(COL_SSN), rs.getString(COL_NOME), rs.getString(COL_COGNOME) });
                }
            }
        }
        return risultati;
    }

    /**
     * Controllo di sicurezza preventivo: prima ancora di vedere se un docente è "idoneo"
     * per la commissione, controlliamo se l'SSN digitato esiste davvero nell'anagrafica di ateneo.
     */
    @Override
    public boolean esisteDocenteDB(String ssnDocente) throws SQLException {
        String query = "SELECT COUNT(*) FROM utente WHERE ssn = ? AND (UPPER(ruolo) = 'DOCENTE' OR UPPER(ruolo) = 'COORDINATORE')";
        try (Connection conn = ConnessioneDatabase.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setString(1, ssnDocente);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }
}