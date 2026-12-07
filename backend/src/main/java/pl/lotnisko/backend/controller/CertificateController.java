package pl.lotnisko.backend.controller;


import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Certificate;
import pl.lotnisko.backend.service.CertificateService;

import java.util.List;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public List<Certificate> getAllCertificates(){
        return certificateService.findAll();
    }

    @PostMapping
    public Certificate addCertificate(@RequestBody Certificate request){
        return certificateService.save(request);
    }

}
