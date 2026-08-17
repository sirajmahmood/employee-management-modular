package com.learning.employeemanagement.employee.service;

import com.learning.employeemanagement.common.exception.DuplicateResourceException;
import com.learning.employeemanagement.common.exception.ResourceNotFoundException;
import com.learning.employeemanagement.department.entity.Department;
import com.learning.employeemanagement.department.repository.DepartmentRepository;
import com.learning.employeemanagement.employee.dto.EmployeeRequestDTO;
import com.learning.employeemanagement.employee.dto.EmployeeResponseDTO;
import com.learning.employeemanagement.employee.entity.Employee;
import com.learning.employeemanagement.employee.repository.EmployeeRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EmployeeServiceImpl {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final NotificationService notificationService;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository,
                                DepartmentRepository departmentRepository,
                                NotificationService notificationService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    @CacheEvict(cacheNames = "employees", allEntries = true)
    public EmployeeResponseDTO createEmployee(EmployeeRequestDTO request) {
        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Employee already exists: " + request.getEmail());
        }
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + request.getDepartmentId()));

        Employee employee = Employee.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .hireDate(request.getHireDate())
                .salary(request.getSalary())
                .status(Employee.EmploymentStatus.ACTIVE)
                .department(department)
                .build();

        Employee saved = employeeRepository.save(employee);
        notificationService.sendWelcomeEmail(saved.getEmail());
        return toResponseDTO(saved);
    }

    @Cacheable(cacheNames = "employees", key = "#id")
    public EmployeeResponseDTO getEmployeeById(Long id) {
        return toResponseDTO(findOrThrow(id));
    }

    public List<EmployeeResponseDTO> getAllEmployees() {
        return employeeRepository.findAll().stream().map(this::toResponseDTO).toList();
    }

    public Page<EmployeeResponseDTO> searchByLastName(String lastName, Pageable pageable) {
        return employeeRepository.findByLastNameContainingIgnoreCase(lastName, pageable)
                .map(this::toResponseDTO);
    }

    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#id")
    public EmployeeResponseDTO updateEmployee(Long id, EmployeeRequestDTO request) {
        Employee employee = findOrThrow(id);
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + request.getDepartmentId()));

        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setEmail(request.getEmail());
        employee.setPhone(request.getPhone());
        employee.setHireDate(request.getHireDate());
        employee.setSalary(request.getSalary());
        employee.setDepartment(department);

        return toResponseDTO(employeeRepository.save(employee));
    }

    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#id")
    public void deleteEmployee(Long id) {
        Employee employee = findOrThrow(id);
        employeeRepository.delete(employee);
    }

    @Transactional
    @CacheEvict(cacheNames = "employees", key = "#id")
    public EmployeeResponseDTO updateStatus(Long id, Employee.EmploymentStatus status) {
        Employee employee = findOrThrow(id);
        employee.setStatus(status);
        return toResponseDTO(employeeRepository.save(employee));
    }

    public List<EmployeeResponseDTO> getByDepartment(Long departmentId) {
        return employeeRepository.findByDepartmentId(departmentId).stream()
                .map(this::toResponseDTO).toList();
    }

    private Employee findOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
    }

    private EmployeeResponseDTO toResponseDTO(Employee employee) {
        EmployeeResponseDTO dto = new EmployeeResponseDTO();
        dto.setId(employee.getId());
        dto.setFirstName(employee.getFirstName());
        dto.setLastName(employee.getLastName());
        dto.setFullName(employee.getFullName());
        dto.setEmail(employee.getEmail());
        dto.setPhone(employee.getPhone());
        dto.setHireDate(employee.getHireDate());
        dto.setSalary(employee.getSalary());
        dto.setStatus(employee.getStatus());
        if (employee.getDepartment() != null) {
            dto.setDepartmentId(employee.getDepartment().getId());
            dto.setDepartmentName(employee.getDepartment().getName());
        }
        dto.setCreatedAt(employee.getCreatedAt());
        dto.setUpdatedAt(employee.getUpdatedAt());
        return dto;
    }
}
