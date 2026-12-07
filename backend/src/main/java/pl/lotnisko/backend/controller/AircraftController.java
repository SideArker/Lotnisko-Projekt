package pl.lotnisko.backend.controller;


import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.service.AircraftService;

import java.util.List;


@RestController
@RequestMapping("/api/aircraft")
public class AircraftController {

    final private AircraftService aircraftService;

    public AircraftController(AircraftService aircraftService) {
        this.aircraftService = aircraftService;
    }

    @GetMapping
    public List<Aircraft> getAllAircraft(){
        return aircraftService.findAll();
    }


    @PostMapping
    public Aircraft addAircraft(@RequestBody Aircraft request){
        return aircraftService.save(request);
    }




}
