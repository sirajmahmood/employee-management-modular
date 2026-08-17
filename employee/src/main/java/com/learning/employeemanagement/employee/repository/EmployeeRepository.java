package com.learning.employeemanagement.employee.repository;

import com.learning.employeemanagement.employee.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Employee> findByStatus(Employee.EmploymentStatus status);

    List<Employee> findByDepartmentId(Long departmentId);

    // Backs employee.spi.EmployeeCountProviderImpl - the only way department
    // ever learns an employee count, now that there's no shared entity graph.
    long countByDepartmentId(Long departmentId);

    Page<Employee> findByLastNameContainingIgnoreCase(String lastName, Pageable pageable);

    @Query("SELECT e FROM Employee e WHERE e.salary BETWEEN :min AND :max")
    List<Employee> findBySalaryRange(@Param("min") BigDecimal min, @Param("max") BigDecimal max);

    @Query(value = "SELECT * FROM employees WHERE hire_date >= DATEADD('YEAR', -1, CURRENT_DATE)",
            nativeQuery = true)
    List<Employee> findEmployeesHiredInLastYear();

    @Modifying
    @Query("UPDATE Employee e SET e.status = :status WHERE e.id = :id")
    int updateEmployeeStatus(@Param("id") Long id, @Param("status") Employee.EmploymentStatus status);
}
