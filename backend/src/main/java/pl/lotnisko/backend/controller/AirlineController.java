package pl.lotnisko.backend.controller;


import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.service.AirlineService;

import java.util.List;

@RestController
@RequestMapping("/api/airlines")
public class AirlineController {

    private final AirlineService airlineService;

    public AirlineController(AirlineService airlineService) {
        this.airlineService = airlineService;
    }

    @GetMapping
    public List<Airline> getAllAirlines(){
        return airlineService.findAll();
    }

    @PostMapping
    public Airline addAirline(@RequestBody Airline request){
        return airlineService.save(request);
    }



}
