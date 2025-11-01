package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Issue {
    private static long nextId = 1;
    private long id;
    private String name;

    // Constructeur par défaut
    public Issue() {
        this.id = nextId++;
    }

    // NOUVEAU : Constructeur qui accepte le nom/titre (pour que le test compile)
    public Issue(String name) {
        this.id = nextId++;
        this.name = name;
    }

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

    // NOUVEAU : getTitle() est une méthode simple qui retourne le 'name'
    public String getTitle() {
        return this.name;
    }

    void setTitle(String title) {
        this.name = title;
    }
}