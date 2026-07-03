package model;

public class DatiRegistrazione {
    private String username;
    private String password;
    private String email;
    private String nome;
    private String cognome;
    private String ruolo;
    private String matricola;
    private String ssn;

    private DatiRegistrazione(Builder builder) {
        this.username = builder.username;
        this.password = builder.password;
        this.email = builder.email;
        this.nome = builder.nome;
        this.cognome = builder.cognome;
        this.ruolo = builder.ruolo;
        this.matricola = builder.matricola;
        this.ssn = builder.ssn;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getEmail() { return email; }
    public String getNome() { return nome; }
    public String getCognome() { return cognome; }
    public String getRuolo() { return ruolo; }
    public String getMatricola() { return matricola; }
    public String getSsn() { return ssn; }

    //Usiamo un builder per zittire SonarCube
    public static class Builder {
        private String username;
        private String password;
        private String email;
        private String nome;
        private String cognome;
        private String ruolo;
        private String matricola;
        private String ssn;

        public Builder setUsername(String username) { this.username = username; return this; }
        public Builder setPassword(String password) { this.password = password; return this; }
        public Builder setEmail(String email) { this.email = email; return this; }
        public Builder setNome(String nome) { this.nome = nome; return this; }
        public Builder setCognome(String cognome) { this.cognome = cognome; return this; }
        public Builder setRuolo(String ruolo) { this.ruolo = ruolo; return this; }
        public Builder setMatricola(String matricola) { this.matricola = matricola; return this; }
        public Builder setSsn(String ssn) { this.ssn = ssn; return this; }

        public DatiRegistrazione build() {
            return new DatiRegistrazione(this);
        }
    }
}