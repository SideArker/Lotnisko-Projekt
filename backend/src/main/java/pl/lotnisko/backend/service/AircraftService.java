package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateAircraftRequest;
import pl.lotnisko.backend.dto.AircraftResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.AircraftRepository;

@Service
public class AircraftService {
    private final AircraftRepository repository;

    public AircraftService(AircraftRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<AircraftResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(AircraftResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional
    public AircraftResponse create(CreateAircraftRequest request) {
        if (!repository.airlineExists(request.airlineId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified airline does not exist");
        }
        Aircraft aircraft = new Aircraft();
        Airline airline = new Airline();
        airline.setAirlineId(request.airlineId());
        aircraft.setAirline(airline);
        aircraft.setModel(request.model());
        aircraft.setRegistration(request.registration());
        aircraft.setSeats(request.seats());
        return AircraftResponse.from(repository.save(aircraft));
    }
}
