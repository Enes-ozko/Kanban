package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Task {
    private static long nextId = 1;

    private long id;
    private String name;

    // Constructeur par défaut
    public Task() {
        this.id = nextId++;
    }

    // Constructeur qui accepte le nom
    public Task(String name) {
        this();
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

    // Méthode pour obtenir le titre (alias pour name)
    public String getTitle() {
        return this.name;
    }
}
