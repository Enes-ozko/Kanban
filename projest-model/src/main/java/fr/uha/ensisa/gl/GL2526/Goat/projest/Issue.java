package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Issue {
    private long id;
    private String name;

    // Constructeur par défaut (optionnel mais conseillé)
    public Issue() {}

    // --- Getters et Setters ---
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}