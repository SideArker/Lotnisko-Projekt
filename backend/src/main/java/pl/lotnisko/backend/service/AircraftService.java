package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.dto.CreateAircraftRequest;
import pl.lotnisko.backend.dto.AircraftResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.AircraftRepository;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;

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

    @Transactional(readOnly = true)
    public AircraftResponse getById(Integer id) {
        return AircraftResponse.from(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public AircraftResponse update(Integer id, CreateAircraftRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        Aircraft current = repository.findById(id).orElseThrow(() -> notFound(id));
        if (!repository.airlineExists(request.airlineId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified airline does not exist");
        }
        if (!current.getAirline().getAirlineId().equals(request.airlineId()) && repository.hasFlights(id)) {
            throw new ConflictException("The airline of an aircraft with flights cannot be changed");
        }
        int soldSeats = repository.maxActiveTicketsOnUpcomingFlights(id);
        if (request.seats() < soldSeats) {
            throw new ConflictException("An upcoming flight of this aircraft already has " + soldSeats + " tickets sold");
        }
        Aircraft aircraft = new Aircraft();
        aircraft.setAircraftId(id);
        Airline airline = new Airline();
        airline.setAirlineId(request.airlineId());
        aircraft.setAirline(airline);
        aircraft.setModel(request.model());
        aircraft.setRegistration(request.registration());
        aircraft.setSeats(request.seats());
        try {
            repository.update(aircraft);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("An aircraft with this registration already exists", exception);
        }
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Aircraft not found: " + id);
    }
}
