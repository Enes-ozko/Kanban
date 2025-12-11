package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class Story {
    private static long nextId = 1;

    private long id;
    private long boardId;
    private String name;
    private long columnId;
    private int position;
    private String description;
    private long swimlaneId;

    public Story() {
        this.id = nextId++;
    }

    public Story(String name) {
        this();
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Story(long boardId, String name) {
        this(name);
        this.boardId = boardId;
    }

    public Story(long boardId, String name, long columnId) {
        this(boardId, name);
        this.columnId = columnId;
        this.position = 0;
    }

    public Story(long boardId, String name, long columnId, int position) {
        this(boardId, name, columnId);
        this.position = position;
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

    public long getColumnId() {
        return columnId;
    }

    public void setColumnId(long columnId) {
        this.columnId = columnId;
    }

    public String getTitle() {
        return this.name;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }
    
    public long getSwimlaneId() {
        return swimlaneId;
    }

    public void setSwimlaneId(long swimlaneId) {
        this.swimlaneId = swimlaneId;
    }
}
