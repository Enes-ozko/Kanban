package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Board {
    private static long nextId = 1;

    private long id;
    private String name;
    private String description;

    public Board() {
        this.id = nextId++;
    }

    public Board(String name) {
        this();
        this.name = name;
    }

    public Board(String name, String description) {
        this(name);
        this.description = description;
    }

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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

