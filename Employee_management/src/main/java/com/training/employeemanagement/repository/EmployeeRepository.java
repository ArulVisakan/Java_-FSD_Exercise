
package com.training.employeemanagement.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.training.employeemanagement.model.Employee;

public interface EmployeeRepository
        extends MongoRepository<Employee, String> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndEmployeeIdNot(
            String email, String employeeId);

    boolean existsByMobileNumber(String mobileNumber);

    boolean existsByMobileNumberAndEmployeeIdNot(
            String mobileNumber, String employeeId);

    List<Employee> findByDepartment(String department);

    List<Employee> findByEmploymentType(String employmentType);
}
