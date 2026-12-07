package pl.lotnisko.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(ApiErrorTests.FailingEndpoint.class)
class ApiErrorTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void postReturnsBadRequestForUnknownReferences() throws Exception {
        String missingCountry = "The specified country does not exist";
        expectError(create("airports", airport("ZZ")), HttpStatus.BAD_REQUEST, missingCountry);
        expectError(create("passengers", """
                {"firstName":"Test","lastName":"Passenger","email":"test@example.test","countryCode":"ZZ"}
                """), HttpStatus.BAD_REQUEST, missingCountry);
        expectError(create("aircraft", "{}"), HttpStatus.BAD_REQUEST, "Provide airline.airlineId");
        expectError(create("aircraft", """
                {"airline":{"airlineId":2147483647}}
                """), HttpStatus.BAD_REQUEST, "The specified airline does not exist");
        expectError(create("tickets", """
                {"flightId":2147483647,"passengerId":1,"seatNumber":"1A","travelClass":"economy"}
                """), HttpStatus.BAD_REQUEST, "The specified flight does not exist");
    }

    @Test
    void keepsAirportValidationDetailsAndDuplicateMessage() throws Exception {
        expectError(create("airports", airport("PL").replace("\"XYX\"", "\"xyx\"")),
                HttpStatus.BAD_REQUEST, "Validation failed")
                .andExpect(jsonPath("$.errors.iataCode").value("must be 3 uppercase letters"));

        create("airports", airport("PL")).andExpect(status().isCreated());
        expectError(create("airports", airport("PL")), HttpStatus.CONFLICT,
                "Airport with IATA code XYX or ICAO code ZXYX already exists");
    }

    @Test
    void translatesDatabaseErrorsWithoutExposingSqlDetails() throws Exception {
        String airline = """
                {"iataCode":"QY","icaoCode":"XQY","name":"Test airline","emergencyPhoneNumber":"+48",
                 "country":{"countryCode":"PL"}}
                """;
        create("airlines", airline).andExpect(status().isOk());
        expectError(create("airlines", airline), HttpStatus.CONFLICT,
                "A record with the same unique values already exists");
        expectError(create("countries", """
                {"countryCode":"ZZ"}
                """), HttpStatus.BAD_REQUEST, "The request violates a data integrity constraint");
    }

    @Test
    void usesTheSameFormatForMvcErrorsAndMissingResources() throws Exception {
        expectError(create("airports", "{invalid"), HttpStatus.BAD_REQUEST, "Failed to read request");
        expectError(mvc.perform(get("/api/airports/2147483647")), HttpStatus.NOT_FOUND,
                "Airport not found: 2147483647");
        mvc.perform(get("/api/airports/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isString());
        mvc.perform(delete("/api/airports"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void hidesUnexpectedExceptionDetails() throws Exception {
        expectError(mvc.perform(get("/api/test/failure")), HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error");
    }

    private ResultActions create(String resource, String body) throws Exception {
        return mvc.perform(post("/api/" + resource).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static ResultActions expectError(ResultActions result, HttpStatus expectedStatus, String message)
            throws Exception {
        return result.andExpect(status().is(expectedStatus.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(expectedStatus.value()))
                .andExpect(jsonPath("$.message").value(message));
    }

    private static String airport(String country) {
        return """
                {"iataCode":"XYX","icaoCode":"ZXYX","name":"Test airport","city":"Test city","countryCode":"%s"}
                """.formatted(country);
    }

    @RestController
    static class FailingEndpoint {
        @GetMapping("/api/test/failure")
        public void fail() {
            throw new IllegalStateException("Internal details");
        }
    }
}
