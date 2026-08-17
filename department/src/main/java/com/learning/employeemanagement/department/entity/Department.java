package com.learning.employeemanagement.department.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Intentionally has NO @OneToMany back-reference to Employee. The original,
 * two-service version of this entity had one (`List<Employee> employees`),
 * which is exactly what would force a circular Maven dependency here:
 * department needing employee's Employee class to compile, while employee
 * already needs department's Department class for its own @ManyToOne side.
 *
 * Employee still owns the foreign key (Employee.department). Anything
 * department needs to know *about* employees - like a count - is obtained
 * through the department.spi.EmployeeCountProvider interface instead of a
 * direct Java object reference. See DepartmentService.
 */
@Entity
@Table(name = "departments")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
