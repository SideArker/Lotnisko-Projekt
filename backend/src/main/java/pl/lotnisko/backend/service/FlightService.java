package pl.lotnisko.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Flight;
import pl.lotnisko.backend.repository.FlightRepository;

import java.time.LocalDate;
import java.util.List;


@Service
public class FlightService {

    private final FlightRepository flightRepository;
    private final static  int MAX_PAGE_SIZE = 100 ;

    public FlightService(FlightRepository flightRepository) {
        this.flightRepository = flightRepository;
    }



    public List<Flight> flightSearch(String from, String to, LocalDate date, int page, int size) {

        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be 0 or greater");
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "size must be between 1 and " + MAX_PAGE_SIZE);
        }
        String origin = normalizeAirportCode(from, "from");
        String destination = normalizeAirportCode(to, "to");

        if (origin != null && origin.equals(destination)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "from and to must be different airports");
        }

        return flightRepository.search(origin, destination, date, page, size);
    }

    private static String normalizeAirportCode(String code, String parameterName){

        if(code == null || code.isBlank() ){
            return null;
        }

        String cleaned = code.trim().toUpperCase();

        if (! cleaned.matches("[A-Z]{3}"))
        {
            throw new ResponseStatusException( HttpStatus.BAD_REQUEST, parameterName + " must be a 3-letter airport code, got: " + cleaned);
        }


        return cleaned;

    }

}
