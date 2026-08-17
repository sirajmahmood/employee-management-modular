package com.learning.employeemanagement.employee.controller;

import com.learning.employeemanagement.common.dto.ApiResponse;
import com.learning.employeemanagement.employee.dto.EmployeeRequestDTO;
import com.learning.employeemanagement.employee.dto.EmployeeResponseDTO;
import com.learning.employeemanagement.employee.entity.Employee;
import com.learning.employeemanagement.employee.service.EmployeeServiceImpl;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeServiceImpl employeeService;

    public EmployeeController(EmployeeServiceImpl employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_create:employees')")
    public ApiResponse<EmployeeResponseDTO> create(@Valid @RequestBody EmployeeRequestDTO request) {
        return ApiResponse.success("Employee created", employeeService.createEmployee(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_read:employees')")
    public ApiResponse<EmployeeResponseDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(employeeService.getEmployeeById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_read:employees')")
    public ApiResponse<List<EmployeeResponseDTO>> getAll() {
        return ApiResponse.success(employeeService.getAllEmployees());
    }

    @GetMapping("/search")
    @PreAuthorize("hasAuthority('PERM_read:employees')")
    public ApiResponse<Page<EmployeeResponseDTO>> search(@RequestParam String lastName, Pageable pageable) {
        return ApiResponse.success(employeeService.searchByLastName(lastName, pageable));
    }

    @GetMapping("/department/{departmentId}")
    @PreAuthorize("hasAuthority('PERM_read:employees')")
    public ApiResponse<List<EmployeeResponseDTO>> getByDepartment(@PathVariable Long departmentId) {
        return ApiResponse.success(employeeService.getByDepartment(departmentId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_update:employees')")
    public ApiResponse<EmployeeResponseDTO> update(@PathVariable Long id,
                                                     @Valid @RequestBody EmployeeRequestDTO request) {
        return ApiResponse.success("Employee updated", employeeService.updateEmployee(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PERM_update:employees')")
    public ApiResponse<EmployeeResponseDTO> updateStatus(@PathVariable Long id,
                                                           @RequestParam Employee.EmploymentStatus status) {
        return ApiResponse.success("Status updated", employeeService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_delete:employees')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ApiResponse.success("Employee deleted", null);
    }
}
