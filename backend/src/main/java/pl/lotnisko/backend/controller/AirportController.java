package pl.lotnisko.backend.controller;


import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.repository.AirportRepository;
import pl.lotnisko.backend.service.AirportService;

import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportService airportService;
    private final AirportRepository airportRepository;

    public AirportController(AirportService airportService, AirportRepository airportRepository) {
        this.airportService = airportService;
        this.airportRepository = airportRepository;
    }

    @GetMapping
    public List<AirportResponse> getAllAirports(){
        return airportService.getAllAirports();
    }

    @PostMapping
    public Airport addAirport(@RequestBody Airport request){
      return airportRepository.save(request);
    }

    @GetMapping("/{id}")
    public AirportResponse getAirportById(@PathVariable Integer id){
        return airportService.getAirportById(id);
    }

}
