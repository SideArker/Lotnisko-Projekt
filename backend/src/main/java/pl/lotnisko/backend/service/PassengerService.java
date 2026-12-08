package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreatePassengerRequest;
import pl.lotnisko.backend.dto.PassengerResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.repository.CountryRepository;
import pl.lotnisko.backend.repository.PassengerRepository;

@Service
public class PassengerService {
    private final PassengerRepository passengerRepository;
    private final CountryRepository countryRepository;

    public PassengerService(PassengerRepository passengerRepository, CountryRepository countryRepository) {
        this.passengerRepository = passengerRepository;
        this.countryRepository = countryRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PassengerResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = passengerRepository.findPage(page, size).stream().map(PassengerResponse::from).toList();
        return PageResponse.of(page, size, content, passengerRepository.countAll());
    }

    @Transactional
    public PassengerResponse createPassenger(CreatePassengerRequest request) {
        Country country = countryRepository.findById(request.getCountryCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist"));
        Passenger passenger = new Passenger();
        passenger.setCitizenshipCountry(country);
        passenger.setEmail(request.getEmail());
        passenger.setFirstName(request.getFirstName());
        passenger.setLastName(request.getLastName());
        passenger.setPhoneNumber(request.getPhoneNumber());
        try {
            return PassengerResponse.from(passengerRepository.save(passenger));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This email address is already in use", exception);
        }
    }

    @Transactional(readOnly = true)
    public PassengerResponse getPassengerById(Integer id) {
        return PassengerResponse.from(findPassenger(id));
    }

    @Transactional
    public PassengerResponse updatePassenger(Integer id, CreatePassengerRequest request) {
        Passenger passenger = findPassenger(id);
        Country country = countryRepository.findById(request.getCountryCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist"));
        passenger.setCitizenshipCountry(country);
        passenger.setEmail(request.getEmail());
        passenger.setFirstName(request.getFirstName());
        passenger.setLastName(request.getLastName());
        passenger.setPhoneNumber(request.getPhoneNumber());
        try {
            passengerRepository.update(passenger);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This email address is already in use", exception);
        }
        return PassengerResponse.from(findPassenger(id));
    }

    private Passenger findPassenger(Integer id) {
        return passengerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found: " + id));
    }
}
