package com.learning.employeemanagement.department.controller;

import com.learning.employeemanagement.common.dto.ApiResponse;
import com.learning.employeemanagement.department.dto.DepartmentRequestDTO;
import com.learning.employeemanagement.department.dto.DepartmentResponseDTO;
import com.learning.employeemanagement.department.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_create:departments')")
    public ApiResponse<DepartmentResponseDTO> create(@Valid @RequestBody DepartmentRequestDTO request) {
        return ApiResponse.success("Department created", departmentService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERM_read:departments')")
    public ApiResponse<List<DepartmentResponseDTO>> getAll() {
        return ApiResponse.success(departmentService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_read:departments')")
    public ApiResponse<DepartmentResponseDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(departmentService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_update:departments')")
    public ApiResponse<DepartmentResponseDTO> update(@PathVariable Long id,
                                                       @Valid @RequestBody DepartmentRequestDTO request) {
        return ApiResponse.success("Department updated", departmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_delete:departments')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return ApiResponse.success("Department deleted", null);
    }
}
