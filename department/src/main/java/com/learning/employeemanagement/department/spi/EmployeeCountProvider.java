package com.learning.employeemanagement.department.spi;

/**
 * Service Provider Interface owned by department, implemented by a bean in
 * the employee module (employee.spi.EmployeeCountProviderImpl). This is what
 * lets DepartmentService report an accurate employee count without ever
 * compiling against the employee module - dependency inversion instead of a
 * direct Maven dependency in that direction.
 */
public interface EmployeeCountProvider {
    int countByDepartmentId(Long departmentId);
}
