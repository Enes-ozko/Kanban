// Java
package fr.uha.ensisa.gl.GL2526.Goat.projest;

public enum StoryColumn {
    BACKLOG("BACKLOG"),
    IN_PROGRESS("In Progress"),
    DONE("Done");

    private final String displayName;

    StoryColumn(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    
    public static StoryColumn fromId(long id) {
        StoryColumn[] values = StoryColumn.values();
        if (id < 0 || id >= values.length) {
            throw new IllegalArgumentException("Invalid column id: " + id);
        }
        return values[(int) id];
    }

    public long getId() {
        return this.ordinal();
    }
}
