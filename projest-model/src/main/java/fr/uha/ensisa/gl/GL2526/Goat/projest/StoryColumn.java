package fr.uha.ensisa.gl.GL2526.Goat.projest;

public enum StoryColumn {
    BACKLOG("To do"),
    IN_PROGRESS("In Progress"),
    DONE("Done");

    private final String displayName;

    StoryColumn(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}


