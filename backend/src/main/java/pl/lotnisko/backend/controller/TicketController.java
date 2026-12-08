package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateTicketRequest;
import pl.lotnisko.backend.dto.TicketResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.TicketService;

import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<TicketResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return TicketResponse.from(service.createTicket(request));
    }

    @GetMapping("/{id}")
    public TicketResponse getTicketById(@PathVariable UUID id) {
        return service.getTicketById(id);
    }

    @PatchMapping("/{id}/cancel")
    public TicketResponse cancelTicket(@PathVariable UUID id) {
        return service.cancelTicket(id);
    }
}
