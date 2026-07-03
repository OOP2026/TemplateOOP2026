package gui;

import controller.Controller;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.SQLException;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;

/**
 * Schermata dedicata ai Docenti.
 * Da qui i prof possono proporre tirocini (interni o esterni) e valutare sia
 * le richieste di tirocinio degli studenti che le tesi finali caricate.
 */
public class DocenteFrame extends JFrame {

    // FIX SONAR: Costanti centralizzate per eliminare i letterali duplicati
    private static final String PREFISSO_ERRORE_DB = "Errore DB: ";
    private static final String TITOLO_ERRORE = "Errore";
    private static final String COL_MATRICOLA = "Matricola";
    private static final String COL_STUDENTE = "Studente";
    private static final String COL_STATO = "Stato";

    private transient Controller controller;
    private JPanel panel1;

    private JTextField txtIdTirocinio;
    private JTextField txtArgomentoTirocinio;
    private JButton btnAggiungiTirocinio;
    private JCheckBox chkTirocinioEsterno;
    private JTextField txtAzienda;
    private JTextField txtReferenteAziendale;

    private JTextField txtMatricolaRichiesta;
    private JTextField txtIdTirocinioValutazione;
    private JButton btnApprovaRichiesta;
    private JTable tblRichiesteStudenti;
    private JTextField txtMatricolaTesi;
    private JButton btnApprovaTesi;
    private JTable tblTesiStudenti;

    private JButton btnHome;

    /**
     * Costruttore della plancia Docente.
     * Associa le azioni ai pulsanti e gestisce l'attivazione/disattivazione
     * dei campi per le aziende.
     *
     * @param controller Il Controller che gestisce i dati
     */
    public DocenteFrame(Controller controller) {
        this.controller = controller;
        setContentPane(panel1);
        setTitle("GUI Docente / Relatore");
        setSize(900, 600);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // FIX SONAR: Spacchettiamo il costruttore delegando la logica a metodi separati
        // per abbattere drasticamente la Cognitive Complexity.
        inizializzaAzioniBottoni();
        inizializzaGestioneCheckbox();

        aggiornaTabellaRichieste();
        aggiornaTabellaTesi();
    }

    // --- METODI DI INIZIALIZZAZIONE ---

    private void inizializzaAzioniBottoni() {
        if (btnHome != null) {
            btnHome.addActionListener(e -> tornaAllaHome());
        }
        btnAggiungiTirocinio.addActionListener(e -> gestisciAggiuntaTirocinio());
        btnApprovaRichiesta.addActionListener(e -> gestisciApprovazioneRichiesta());
        btnApprovaTesi.addActionListener(e -> gestisciApprovazioneTesi());
    }

    private void tornaAllaHome() {
        new LoginFrame(controller).setVisible(true);
        dispose();
    }

    /**
     * Se spunto la checkbox "Tirocinio Esterno", sblocca i campi Azienda e Referente.
     */
    private void inizializzaGestioneCheckbox() {
        if (chkTirocinioEsterno != null) {
            chkTirocinioEsterno.addActionListener(e -> gestisciStatoCheckbox());
            txtAzienda.setEnabled(false);
            txtReferenteAziendale.setEnabled(false);
        }
    }

    private void gestisciStatoCheckbox() {
        boolean isEsterno = chkTirocinioEsterno.isSelected();
        txtAzienda.setEnabled(isEsterno);
        txtReferenteAziendale.setEnabled(isEsterno);
        if (!isEsterno) {
            txtAzienda.setText("");
            txtReferenteAziendale.setText("");
        }
    }

    // --- GESTIONE LOGICA DEI BOTTONI ---

    /**
     * Inserisce nel database l'argomento di tirocinio.
     * Distingue automaticamente tra tirocinio interno o esterno.
     */
    private void gestisciAggiuntaTirocinio() {
        try {
            int id = Integer.parseInt(txtIdTirocinio.getText());
            String argomento = txtArgomentoTirocinio.getText();

            if (chkTirocinioEsterno != null && chkTirocinioEsterno.isSelected()) {
                inserisciTirocinioEsterno(id, argomento);
            } else {
                controller.docenteAggiungiTirocinio(id, argomento);
                JOptionPane.showMessageDialog(this, "Nuovo argomento di tirocinio INTERNO aggiunto!");
            }

            txtIdTirocinio.setText("");
            txtArgomentoTirocinio.setText("");

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "L'ID deve essere un numero!", TITOLO_ERRORE, JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) { // FIX SONAR: Cattura solo eccezioni di database, non generiche
            JOptionPane.showMessageDialog(this, PREFISSO_ERRORE_DB + ex.getMessage(), TITOLO_ERRORE, JOptionPane.ERROR_MESSAGE);
        }
    }

    private void inserisciTirocinioEsterno(int id, String argomento) throws SQLException {
        String azienda = txtAzienda.getText();
        String referente = txtReferenteAziendale.getText();

        if (azienda.isEmpty() || referente.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Per i tirocini esterni devi indicare Azienda e Referente!", "Dati Mancanti", JOptionPane.WARNING_MESSAGE);
            return;
        }

        controller.docenteAggiungiTirocinioEsterno(id, argomento, azienda, referente);
        JOptionPane.showMessageDialog(this, "Nuovo tirocinio ESTERNO (Aziendale) aggiunto!");
    }

    /**
     * Apre un popup che chiede al professore se vuole ACCETTARE o RIFIUTARE la richiesta.
     */
    private void gestisciApprovazioneRichiesta() {
        String matricola = txtMatricolaRichiesta.getText();
        String idTirocinioStr = txtIdTirocinioValutazione.getText();

        if (matricola.isEmpty() || idTirocinioStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Inserisci sia la matricola che l'ID tirocinio!", TITOLO_ERRORE, JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int idTirocinio = Integer.parseInt(idTirocinioStr);
            int scelta = JOptionPane.showConfirmDialog(this,
                    "Approvare la richiesta per la matricola " + matricola + " (ID: " + idTirocinio + ")?",
                    "Valutazione", JOptionPane.YES_NO_CANCEL_OPTION);

            eseguiValutazioneRichiesta(scelta, matricola, idTirocinio);

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "L'ID tirocinio deve essere un numero!", TITOLO_ERRORE, JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PREFISSO_ERRORE_DB + ex.getMessage(), TITOLO_ERRORE, JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eseguiValutazioneRichiesta(int scelta, String matricola, int idTirocinio) throws SQLException {
        if (scelta == JOptionPane.YES_OPTION) {
            controller.docenteValutaRichiesta(matricola, idTirocinio, true);
            JOptionPane.showMessageDialog(this, "Richiesta approvata!");
            aggiornaTabellaRichieste();
            aggiornaTabellaTesi(); // Aggiorniamo anche le tesi per i nuovi sblocchi
        } else if (scelta == JOptionPane.NO_OPTION) {
            controller.docenteValutaRichiesta(matricola, idTirocinio, false);
            JOptionPane.showMessageDialog(this, "Richiesta rifiutata.");
            aggiornaTabellaRichieste();
        }
    }

    /**
     * Valuta l'elaborato finale (tesi).
     * Il professore può guardarla e approvarla (o rifiutarla).
     */
    private void gestisciApprovazioneTesi() {
        String matricolaStudente = txtMatricolaTesi.getText();
        if (matricolaStudente.isEmpty()) return;

        int scelta = JOptionPane.showConfirmDialog(this,
                "Vuoi APPROVARE la tesi dello studente " + matricolaStudente + "?",
                "Valutazione Tesi", JOptionPane.YES_NO_CANCEL_OPTION);

        try {
            if (scelta == JOptionPane.YES_OPTION) {
                controller.docenteValutaTesi(matricolaStudente, true);
                JOptionPane.showMessageDialog(this, "Elaborato finale approvato!");
                aggiornaTabellaTesi();
            } else if (scelta == JOptionPane.NO_OPTION) {
                controller.docenteValutaTesi(matricolaStudente, false);
                JOptionPane.showMessageDialog(this, "Elaborato finale rifiutato!");
                aggiornaTabellaTesi();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PREFISSO_ERRORE_DB + ex.getMessage(), TITOLO_ERRORE, JOptionPane.ERROR_MESSAGE);
        }
    }

    // --- GESTIONE DELLE TABELLE ---

    private DefaultTableModel creaModelloTabella(String[] colonne) {
        return new DefaultTableModel(colonne, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    /**
     * Ripopola la tabella con le richieste in attesa mandate dagli studenti.
     */
    private void aggiornaTabellaRichieste() {
        try {
            String[] colonne = {COL_MATRICOLA, COL_STUDENTE, "ID Tirocinio", "Argomento", COL_STATO};
            DefaultTableModel model = creaModelloTabella(colonne);

            for (String[] riga : controller.getRichiestePerDocente()) model.addRow(riga);

            if (tblRichiesteStudenti != null) {
                tblRichiesteStudenti.setModel(model);
                aggiungiListenerTabellaRichieste(); // FIX SONAR: Metodo estratto
            }
        } catch (SQLException ex) {
            // FIX SONAR: Sostituito printStackTrace con un Dialog utente appropriato
            JOptionPane.showMessageDialog(this, PREFISSO_ERRORE_DB + ex.getMessage(), TITOLO_ERRORE, JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aggiungiListenerTabellaRichieste() {
        for(MouseListener ml : tblRichiesteStudenti.getMouseListeners()) tblRichiesteStudenti.removeMouseListener(ml);
        tblRichiesteStudenti.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int rigaSelezionata = tblRichiesteStudenti.getSelectedRow();
                if (rigaSelezionata != -1) {
                    txtMatricolaRichiesta.setText(tblRichiesteStudenti.getValueAt(rigaSelezionata, 0).toString());
                    txtIdTirocinioValutazione.setText(tblRichiesteStudenti.getValueAt(rigaSelezionata, 2).toString());
                }
            }
        });
    }

    /**
     * Ripopola la tabella delle tesi caricate e visibili al docente.
     */
    private void aggiornaTabellaTesi() {
        try {
            String[] colonne = {COL_MATRICOLA, COL_STUDENTE, "Titolo Tesi", "File PDF", COL_STATO};
            DefaultTableModel model = creaModelloTabella(colonne);

            for (String[] riga : controller.getTesiPerDocente()) model.addRow(riga);

            if (tblTesiStudenti != null) {
                tblTesiStudenti.setModel(model);
                aggiungiListenerTabellaTesi(); // FIX SONAR: Metodo estratto
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PREFISSO_ERRORE_DB + ex.getMessage(), TITOLO_ERRORE, JOptionPane.ERROR_MESSAGE);
        }
    }

    private void aggiungiListenerTabellaTesi() {
        for(MouseListener ml : tblTesiStudenti.getMouseListeners()) tblTesiStudenti.removeMouseListener(ml);
        tblTesiStudenti.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int rigaSelezionata = tblTesiStudenti.getSelectedRow();
                if (rigaSelezionata != -1) {
                    txtMatricolaTesi.setText(tblTesiStudenti.getValueAt(rigaSelezionata, 0).toString());
                }
            }
        });
    }
}