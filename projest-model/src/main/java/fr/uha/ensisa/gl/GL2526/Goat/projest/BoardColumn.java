package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class BoardColumn {
    private long id;
    private long boardId;
    private String name;
    private int position;
    private int maxStories;

    public BoardColumn() {}

    public BoardColumn(long boardId, String name, int position, int maxStories) {
        this.boardId = boardId;
        this.name = name;
        this.position = position;
        this.maxStories = maxStories;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getBoardId() { return boardId; }
    public void setBoardId(long boardId) { this.boardId = boardId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public int getMaxStories() { return maxStories; }
    public void setMaxStories(int maxStories) { this.maxStories = maxStories; }
}