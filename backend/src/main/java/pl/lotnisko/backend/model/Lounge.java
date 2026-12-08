package pl.lotnisko.backend.model;

public class Lounge {

    private Integer loungeId;

    private Terminal terminal;

    private String name;

    private Integer capacity;

    public Lounge() {
    }

    public Integer getLoungeId() {
        return loungeId;
    }

    public void setLoungeId(Integer loungeId) {
        this.loungeId = loungeId;
    }

    public Terminal getTerminal() {
        return terminal;
    }

    public void setTerminal(Terminal terminal) {
        this.terminal = terminal;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }
}