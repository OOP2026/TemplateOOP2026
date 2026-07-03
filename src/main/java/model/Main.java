package model;

import java.time.LocalDate; // FIX: Importiamo LocalDate al posto di util.Date

/**
 * The type Main.
 */
public class Main {
	/**
	 * The entry point of application.
	 *
	 * @param args the input arguments
	 */
	@SuppressWarnings("java:S106")
	public static void main(String[] args) {
		Docente d = new Docente("prof_mario", "ciao000", "mariorossi@professore.it", "Mario", "Rossi", "SSN000");
		Studente s = new Studente("lolloz", "ciao123", "lorenzo@studente.it", "Lorenzo", "Mollo", "DE1086");
		Coordinatore c = new Coordinatore("coord_anna", "ciao321", "annaversi@professore.it", "Carolina", "Monaco", "SSN321");

		Tirocinio tirocinio1 = d.aggiungiTirocinio(1, "Esperienza Java");

		// FIX: Sostituito new Date() con LocalDate.now()
		RichiestaTirocinio req = s.richiediTirocinio(d, tirocinio1, LocalDate.now());
		d.valutaRichiesta(req, true);

		// FIX: Sostituito new Date() con LocalDate.now()
		SedutaDiLaurea sed = c.inserisciSeduta(LocalDate.now(), "09:00", "Aula Magna", "S01");
		c.aggiungiDocenteACommissione(d, sed);

		Tesi tesi = s.caricaTesi("Titolo Tesi", "Desktop/tesi.pdf");

		// FIX: Sostituito new Date() con LocalDate.now()
		PrenotazioneLaurea prenotazione = s.prenotaSedutaLaurea(s, tesi, sed, LocalDate.now());
		d.valutaTesi(tesi, true);

		if (tesi.getStato() == StatoTesi.ACCETTATO) {
			prenotazione.setStato(StatoLaurea.ACCETTATO);
		}

		System.out.println("Stato finale prenotazione: " + prenotazione.getStato());
	}
}