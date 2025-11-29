package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Story {
    private static long nextId = 1;

    private long id;
    private long boardId;
    private String name;
    private StoryColumn column = StoryColumn.BACKLOG;

    public Story() {
        this.id = nextId++;
    }

    public Story(String name) {
        this();
        this.name = name;
    }

    public Story(long boardId, String name) {
        this(name);
        this.boardId = boardId;
    }

    public Story(long boardId, String name, StoryColumn column) {
        this(boardId, name);
        this.column = column == null ? StoryColumn.BACKLOG : column;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getBoardId() {
        return boardId;
    }

    public void setBoardId(long boardId) {
        this.boardId = boardId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public StoryColumn getColumn() {
        return column;
    }

    public void setColumn(StoryColumn column) {
        this.column = column == null ? StoryColumn.BACKLOG : column;
    }

    public String getTitle() {
        return this.name;
    }
}
