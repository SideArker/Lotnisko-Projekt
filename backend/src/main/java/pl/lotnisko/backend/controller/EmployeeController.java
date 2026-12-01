package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Employee;
import pl.lotnisko.backend.repository.EmployeeRepository;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeRepository employeeRepository;

    public EmployeeController(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    @PostMapping
    public Employee addEmployee(
            @Valid @RequestBody Employee request
    ) {
        return employeeRepository.save(request);
    }
}