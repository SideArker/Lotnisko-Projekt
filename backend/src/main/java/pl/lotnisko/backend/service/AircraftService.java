package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateAircraftRequest;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.AircraftRepository;

import java.util.List;

@Service
public class AircraftService {
    private final AircraftRepository repository;

    public AircraftService(AircraftRepository repository) {
        this.repository = repository;
    }

    public List<Aircraft> findAll() {
        return repository.findAll();
    }

    public Aircraft create(CreateAircraftRequest request) {
        if (!repository.referenceExists(request.airlineId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified airline does not exist");
        }
        Aircraft aircraft = new Aircraft();
        Airline airline = new Airline();
        airline.setAirlineId(request.airlineId());
        aircraft.setAirline(airline);
        aircraft.setModel(request.model());
        aircraft.setRegistration(request.registration());
        aircraft.setSeats(request.seats());
        return repository.save(aircraft);
    }
}
