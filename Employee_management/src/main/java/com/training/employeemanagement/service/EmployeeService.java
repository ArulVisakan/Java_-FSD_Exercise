
package com.training.employeemanagement.service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.training.employeemanagement.dto.EmployeeRequest;
import com.training.employeemanagement.dto.EmployeeResponse;
import com.training.employeemanagement.exception.DuplicateEmployeeException;
import com.training.employeemanagement.exception.ResourceNotFoundException;
import com.training.employeemanagement.model.Employee;
import com.training.employeemanagement.repository.EmployeeRepository;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    private static final Set<String> DEPARTMENTS = Set.of(
            "IT", "HR", "FINANCE", "MARKETING", "SALES", "OPERATIONS"
    );

    private static final Set<String> GENDERS = Set.of(
            "MALE", "FEMALE", "OTHER"
    );

    private static final Set<String> TYPES = Set.of(
            "FULL_TIME", "PART_TIME", "CONTRACT"
    );

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    // CREATE EMPLOYEE
    public EmployeeResponse createEmployee(EmployeeRequest r) {

        validateBusinessRules(r);
        checkDuplicates(r, null);

        Employee employee = new Employee(
                null,
                r.getFirstName().trim(),
                r.getLastName().trim(),
                normalize(r.getEmail()),
                r.getMobileNumber(),
                r.getDateOfBirth(),
                upper(r.getGender()),
                upper(r.getDepartment()),
                r.getDesignation().trim(),
                r.getSalary(),
                r.getJoiningDate(),
                upper(r.getEmploymentType()),
                r.getExperience(),
                List.copyOf(r.getSkills()),
                r.getPinCode(),
                r.getAddress().trim()
        );

        Employee savedEmployee = employeeRepository.save(employee);

        return toResponse(savedEmployee);
    }

    // GET ALL EMPLOYEES
    public List<EmployeeResponse> getAllEmployees() {

        return employeeRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET EMPLOYEE BY ID
    public EmployeeResponse getEmployeeById(String id) {

        return toResponse(findEmployee(id));
    }

    // UPDATE EMPLOYEE
    public EmployeeResponse updateEmployee(String id, EmployeeRequest r) {

        Employee employee = findEmployee(id);

        validateBusinessRules(r);
        checkDuplicates(r, id);

        employee.setFirstName(r.getFirstName().trim());
        employee.setLastName(r.getLastName().trim());
        employee.setEmail(normalize(r.getEmail()));
        employee.setMobileNumber(r.getMobileNumber());
        employee.setDateOfBirth(r.getDateOfBirth());
        employee.setGender(upper(r.getGender()));
        employee.setDepartment(upper(r.getDepartment()));
        employee.setDesignation(r.getDesignation().trim());
        employee.setSalary(r.getSalary());
        employee.setJoiningDate(r.getJoiningDate());
        employee.setEmploymentType(upper(r.getEmploymentType()));
        employee.setExperience(r.getExperience());
        employee.setSkills(List.copyOf(r.getSkills()));
        employee.setPinCode(r.getPinCode());
        employee.setAddress(r.getAddress().trim());

        Employee updatedEmployee = employeeRepository.save(employee);

        return toResponse(updatedEmployee);
    }

    // DELETE EMPLOYEE
    public void deleteEmployee(String id) {

        Employee employee = findEmployee(id);

        employeeRepository.delete(employee);
    }

    // GET EMPLOYEES BY DEPARTMENT
    public List<EmployeeResponse> getByDepartment(String department) {

        String d = upper(department);

        if (!DEPARTMENTS.contains(d)) {
            throw new IllegalArgumentException(
                    "Invalid department. Allowed: " + DEPARTMENTS
            );
        }

        return employeeRepository.findByDepartment(d)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET EMPLOYEES BY EMPLOYMENT TYPE
    public List<EmployeeResponse> getByType(String type) {

        String t = upper(type);

        if (!TYPES.contains(t)) {
            throw new IllegalArgumentException(
                    "Employment type must be FULL_TIME, PART_TIME or CONTRACT"
            );
        }

        return employeeRepository.findByEmploymentType(t)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // FIND EMPLOYEE
    private Employee findEmployee(String id) {

        return employeeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + id
                        )
                );
    }

    // VALIDATE BUSINESS RULES
    private void validateBusinessRules(EmployeeRequest r) {

        if (!GENDERS.contains(upper(r.getGender()))) {
            throw new IllegalArgumentException(
                    "Gender must be MALE, FEMALE or OTHER"
            );
        }

        if (!DEPARTMENTS.contains(upper(r.getDepartment()))) {
            throw new IllegalArgumentException(
                    "Invalid department. Allowed: " + DEPARTMENTS
            );
        }

        if (!TYPES.contains(upper(r.getEmploymentType()))) {
            throw new IllegalArgumentException(
                    "Employment type must be FULL_TIME, PART_TIME or CONTRACT"
            );
        }

        int age = Period.between(
                r.getDateOfBirth(),
                LocalDate.now()
        ).getYears();

        if (age < 18) {
            throw new IllegalArgumentException(
                    "Employee must be at least 18 years old"
            );
        }
    }

    // CHECK DUPLICATES
    private void checkDuplicates(EmployeeRequest r, String currentId) {

        String email = normalize(r.getEmail());

        boolean emailExists;

        if (currentId == null) {
            emailExists =
                    employeeRepository.existsByEmailIgnoreCase(email);
        } else {
            emailExists =
                    employeeRepository.existsByEmailIgnoreCaseAndEmployeeIdNot(
                            email, currentId
                    );
        }

        if (emailExists) {
            throw new DuplicateEmployeeException(
                    "Email is already registered"
            );
        }

        boolean mobileExists;

        if (currentId == null) {
            mobileExists =
                    employeeRepository.existsByMobileNumber(
                            r.getMobileNumber()
                    );
        } else {
            mobileExists =
                    employeeRepository.existsByMobileNumberAndEmployeeIdNot(
                            r.getMobileNumber(), currentId
                    );
        }

        if (mobileExists) {
            throw new DuplicateEmployeeException(
                    "Mobile number is already registered"
            );
        }
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String upper(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    // CONVERT EMPLOYEE TO RESPONSE
    private EmployeeResponse toResponse(Employee e) {

        return new EmployeeResponse(
                e.getEmployeeId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getMobileNumber(),
                e.getDateOfBirth(),
                e.getGender(),
                e.getDepartment(),
                e.getDesignation(),
                e.getSalary(),
                e.getJoiningDate(),
                e.getEmploymentType(),
                e.getExperience(),
                e.getSkills(),
                e.getPinCode(),
                e.getAddress()
        );
    }
}
