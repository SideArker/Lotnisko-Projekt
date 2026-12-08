package pl.lotnisko.backend.model;

public class Certificate {

    private Integer certificateId;

    private String name;

    public Certificate() {
    }

    public Integer getCertificateId() {
        return certificateId;
    }

    public void setCertificateId(Integer certificateId) {
        this.certificateId = certificateId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
