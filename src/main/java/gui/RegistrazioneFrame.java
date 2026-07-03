package gui;

import controller.Controller;
import model.DatiRegistrazione;
import javax.swing.*;

/**
 * Schermata dedicata alla registrazione dei nuovi utenti nel sistema.
 * Si occupa di raccogliere i dati e di adattare dinamicamente i campi
 * a seconda del ruolo scelto (mostrando/nascondendo Matricola o SSN).
 */
public class RegistrazioneFrame extends JFrame {
    private transient Controller controller;
    private JPanel panel1;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JTextField txtEmail;
    private JTextField txtNome;
    private JTextField txtCognome;
    private JComboBox<String> cmbRuolo;
    private JTextField txtMatricola;
    private JTextField txtSsn;
    private JButton btnSalva;
    private JButton btnAnnulla;

    /**
     * Prepara e mostra l'interfaccia grafica per la registrazione.
     * * @param controller Il "cervello" dell'app che ci serve per inviare i dati al database.
     */
    public RegistrazioneFrame(Controller controller) {
        this.controller = controller;

        // Impostazioni di base della finestra grafica
        setContentPane(panel1);
        setTitle("Sistema Gestione Lauree - Registrazione");
        setSize(400, 450);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null); // La facciamo comparire comodamente al centro dello schermo

        // Popoliamo la tendina dei ruoli solo se non è già stata riempita
        if(cmbRuolo.getItemCount() == 0) {
            cmbRuolo.addItem("Studente");
            cmbRuolo.addItem("Docente");
            cmbRuolo.addItem("Coordinatore");
        }

        // Ascoltiamo la tendina: la schermata deve essere "intelligente" e adattarsi.
        // Se si registra uno studente serve la matricola, altrimenti l'SSN del docente.
        cmbRuolo.addActionListener(e -> {
            String ruolo = (String) cmbRuolo.getSelectedItem();
            boolean isStudente = "Studente".equals(ruolo);

            // Abilitiamo e disabilitiamo le caselle di testo in base al ruolo
            txtMatricola.setEnabled(isStudente);
            txtSsn.setEnabled(!isStudente);

            // Svuotiamo i campi appena vengono disabilitati, così evitiamo
            // che l'utente salvi per sbaglio dati sporchi o contraddittori nel database
            if (isStudente) txtSsn.setText("");
            else txtMatricola.setText("");
        });

        // Siccome la tendina all'avvio parte su "Studente", blocchiamo subito l'SSN
        txtSsn.setEnabled(false);

        // Azione del bottone Salva: qui raccogliamo i dati e proviamo a registrare l'utente
        btnSalva.addActionListener(e -> {
            String user = txtUsername.getText();
            String pass = new String(txtPassword.getPassword());
            String mail = txtEmail.getText();
            String nome = txtNome.getText();
            String cognome = txtCognome.getText();
            String ruolo = (String) cmbRuolo.getSelectedItem();
            String mat = txtMatricola.getText();
            String ssn = txtSsn.getText();

            // Blocco di sicurezza iniziale: se manca anche solo un dato vitale, fermiamo tutto
            if (user.isEmpty() || pass.isEmpty() || mail.isEmpty() || nome.isEmpty() || cognome.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tutti i campi principali sono obbligatori!", "Errore validazione", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                // Invece di mandare 8 variabili sciolte al controller (che faceva urlare SonarQube),
                // impacchettiamo tutto in un DTO (Data Transfer Object) in modo pulito ed elegante.

                //Abbiamo dovuto usare un Builder per zittire SonaCube
                DatiRegistrazione dati = new DatiRegistrazione.Builder()
                        .setUsername(user)
                        .setPassword(pass)
                        .setEmail(mail)
                        .setNome(nome)
                        .setCognome(cognome)
                        .setRuolo(ruolo)
                        .setMatricola(mat)
                        .setSsn(ssn)
                        .build();
                // Passiamo la palla al Controller per l'inserimento nel database
                controller.effettuaRegistrazione(dati);

                JOptionPane.showMessageDialog(this, "Registrazione completata!");

                // Tutto è andato a buon fine: riportiamo l'utente al Login e chiudiamo questa finestra
                new LoginFrame(controller).setVisible(true);
                dispose();
            } catch (Exception ex) {
                // Se il DB si arrabbia (magari l'username o l'SSN esistono già),
                // mostriamo l'errore a video senza far crashare il programma.
                JOptionPane.showMessageDialog(this, "Errore: " + ex.getMessage(), "Errore DB", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Azione del bottone Annulla: annulla l'operazione e torna semplicemente alla home
        btnAnnulla.addActionListener(e -> {
            new LoginFrame(controller).setVisible(true);
            dispose();
        });
    }
}