package fr.uha.ensisa.gl.GL2526.Goat.projest;

public class BoardColumn {
    private long id;
    private long boardId;
    private String name;
    private int position;

    public BoardColumn() {}

    public BoardColumn(long boardId, String name, int position) {
        this.boardId = boardId;
        this.name = name;
        this.position = position;
    }

    // Getters and Setters (à compléter pour tous les champs)
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getBoardId() { return boardId; }
    public void setBoardId(long boardId) { this.boardId = boardId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}