package com.npst.jobtracker.company;

import com.npst.jobtracker.common.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Parent entity: a company and the role being applied for.
 *
 * <p>Applications are deliberately <em>not</em> mapped as a collection here. The
 * child list is always read through {@code ApplicationRepository} with paging, so
 * a {@code @OneToMany} would only invite accidental full-collection loads.
 */
@Entity
@Table(name = "companies", uniqueConstraints = @UniqueConstraint(
        name = "uk_company_name_role_location",
        columnNames = {"name", "role", "location"}))
public class Company extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 120)
    private String role;

    @Column(nullable = false, length = 120)
    private String location;

    protected Company() {
        // required by JPA
    }

    public Company(String name, String role, String location) {
        this.name = name;
        this.role = role;
        this.location = location;
    }

    /** Applies an edit in place; the id and audit columns are never touched. */
    public void update(String name, String role, String location) {
        this.name = name;
        this.role = role;
        this.location = location;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public String getLocation() {
        return location;
    }
}
