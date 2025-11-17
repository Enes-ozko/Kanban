package fr.uha.ensisa.gl.GL2526.Goat.projest;

import java.time.LocalDate;

public class Milestone {
    private static long nextId = 1;
    private long id;
    private String name;
    private LocalDate startDate;
    private LocalDate endDate;

    // Constructeur par défaut
    public Milestone() {
        this.id = nextId++;
    }

    // Constructeur qui accepte le nom
    public Milestone(String name) {
        this.id = nextId++;
        this.name = name;
    }

    // Constructeur complet
    public Milestone(String name, LocalDate startDate, LocalDate endDate) {
        this.id = nextId++;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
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

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}

