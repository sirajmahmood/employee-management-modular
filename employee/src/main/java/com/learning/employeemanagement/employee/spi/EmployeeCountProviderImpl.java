package com.learning.employeemanagement.employee.spi;

import com.learning.employeemanagement.department.spi.EmployeeCountProvider;
import com.learning.employeemanagement.employee.repository.EmployeeRepository;
import org.springframework.stereotype.Component;

/**
 * The employee side of department.spi.EmployeeCountProvider. This is the
 * only class in the whole codebase that both modules "know about" each
 * other through, and even then only via the interface department owns -
 * department never references this class directly.
 */
@Component
public class EmployeeCountProviderImpl implements EmployeeCountProvider {

    private final EmployeeRepository employeeRepository;

    public EmployeeCountProviderImpl(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    public int countByDepartmentId(Long departmentId) {
        return (int) employeeRepository.countByDepartmentId(departmentId);
    }
}
