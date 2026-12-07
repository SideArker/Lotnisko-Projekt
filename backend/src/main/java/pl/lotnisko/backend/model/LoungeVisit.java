package pl.lotnisko.backend.model;

import java.time.Instant;

public class LoungeVisit {

    private Integer visitId;

    private LoungeAccess access;

    private Lounge lounge;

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