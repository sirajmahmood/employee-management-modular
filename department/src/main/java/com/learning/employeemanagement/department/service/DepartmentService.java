package com.learning.employeemanagement.department.service;

import com.learning.employeemanagement.common.exception.DuplicateResourceException;
import com.learning.employeemanagement.common.exception.ResourceNotFoundException;
import com.learning.employeemanagement.department.dto.DepartmentRequestDTO;
import com.learning.employeemanagement.department.dto.DepartmentResponseDTO;
import com.learning.employeemanagement.department.entity.Department;
import com.learning.employeemanagement.department.repository.DepartmentRepository;
import com.learning.employeemanagement.department.spi.EmployeeCountProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    // ObjectProvider (not a direct constructor dependency) so this module
    // degrades gracefully - reporting employeeCount=0 - if the employee
    // module isn't on the classpath at all, rather than failing to start.
    private final ObjectProvider<EmployeeCountProvider> employeeCountProvider;

    public DepartmentService(DepartmentRepository departmentRepository,
                              ObjectProvider<EmployeeCountProvider> employeeCountProvider) {
        this.departmentRepository = departmentRepository;
        this.employeeCountProvider = employeeCountProvider;
    }

    @Transactional
    public DepartmentResponseDTO create(DepartmentRequestDTO request) {
        if (departmentRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Department already exists: " + request.getName());
        }
        Department department = Department.builder()
                .name(request.getName())
                .description(request.getDescription())
                .build();
        return toDto(departmentRepository.save(department));
    }

    public DepartmentResponseDTO getById(Long id) {
        return toDto(findOrThrow(id));
    }

    public List<DepartmentResponseDTO> getAll() {
        return departmentRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional
    public DepartmentResponseDTO update(Long id, DepartmentRequestDTO request) {
        Department department = findOrThrow(id);
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        return toDto(departmentRepository.save(department));
    }

    @Transactional
    public void delete(Long id) {
        Department department = findOrThrow(id);
        departmentRepository.delete(department);
    }

    private Department findOrThrow(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found: " + id));
    }

    private DepartmentResponseDTO toDto(Department department) {
        EmployeeCountProvider provider = employeeCountProvider.getIfAvailable();
        int count = provider == null ? 0 : provider.countByDepartmentId(department.getId());
        return new DepartmentResponseDTO(
                department.getId(), department.getName(), department.getDescription(), count);
    }
}
