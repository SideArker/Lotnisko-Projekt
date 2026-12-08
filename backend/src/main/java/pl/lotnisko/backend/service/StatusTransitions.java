package pl.lotnisko.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.exception.ConflictException;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Allowed status changes for one resource. Every known status is a key; final statuses map to an empty set.
 */
final class StatusTransitions {
    private final String resourceName;
    private final Map<String, Set<String>> allowed;

    StatusTransitions(String resourceName, Map<String, Set<String>> allowed) {
        this.resourceName = resourceName;
        this.allowed = allowed;
    }

    /** 400 for an unknown status, 409 when the change is not allowed from the current status. */
    void check(String current, String next) {
        if (!allowed.containsKey(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown " + resourceName + " status: " + next + ". Allowed values: " + new TreeSet<>(allowed.keySet()));
        }
        if (next.equals(current)) {
            throw new ConflictException("The " + resourceName + " already has status " + next);
        }
        if (!allowed.getOrDefault(current, Set.of()).contains(next)) {
            throw new ConflictException("Cannot change " + resourceName + " status from " + current + " to " + next);
        }
    }
}
