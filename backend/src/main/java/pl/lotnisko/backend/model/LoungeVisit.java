package pl.lotnisko.backend.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "lounge_visits")
public class LoungeVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer visitId;

    @ManyToOne
    @JoinColumn(name = "access_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LoungeAccess access;

    @ManyToOne
    @JoinColumn(name = "lounge_id", nullable = false)
    private Lounge lounge;

    @Column(nullable = false)
    private Instant entryTime;

    private Instant exitTime;

    public LoungeVisit() {
    }

    public Integer getVisitId() {
        return visitId;
    }

    public void setVisitId(Integer visitId) {
        this.visitId = visitId;
    }

    public LoungeAccess getAccess() {
        return access;
    }

    public void setAccess(LoungeAccess access) {
        this.access = access;
    }

    public Lounge getLounge() {
        return lounge;
    }

    public void setLounge(Lounge lounge) {
        this.lounge = lounge;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public void setEntryTime(Instant entryTime) {
        this.entryTime = entryTime;
    }

    public Instant getExitTime() {
        return exitTime;
    }

    public void setExitTime(Instant exitTime) {
        this.exitTime = exitTime;
    }
}