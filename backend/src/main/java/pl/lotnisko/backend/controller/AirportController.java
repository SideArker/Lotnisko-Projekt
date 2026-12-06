package pl.lotnisko.backend.controller;


import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.dto.CreateAirportRequest;
import pl.lotnisko.backend.service.AirportService;

import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportService airportService;

    public AirportController(AirportService airportService) {
        this.airportService = airportService;
    }

    @GetMapping
    public List<AirportResponse> getAllAirports(){
        return airportService.getAllAirports();
    }

    @PostMapping
    public ResponseEntity<Void> addAirport(@Valid @RequestBody CreateAirportRequest request){
      airportService.createAirport(request);
      return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/{id}")
    public AirportResponse getAirportById(@PathVariable Integer id){
        return airportService.getAirportById(id);
    }

}
