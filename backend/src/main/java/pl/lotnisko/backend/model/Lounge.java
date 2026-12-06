package pl.lotnisko.backend.model;

import jakarta.persistence.*;

@Entity
@Table(
        name = "lounges",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_lounge_per_terminal",
                columnNames = {"terminal_id", "name"}
        )
)
public class Lounge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer loungeId;

    @ManyToOne
    @JoinColumn(name = "terminal_id", nullable = false)
    private Terminal terminal;

    @Column(nullable = false)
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