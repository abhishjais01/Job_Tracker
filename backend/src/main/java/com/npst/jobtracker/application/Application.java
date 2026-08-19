package com.npst.jobtracker.application;

import com.npst.jobtracker.common.Auditable;
import com.npst.jobtracker.company.Company;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Child entity: one application submitted to a {@link Company}.
 */
@Entity
@Table(name = "applications")
public class Application extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Lazy because most reads of an application do not need the parent loaded;
     * the ones that do run inside a transaction and trigger the fetch there.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(name = "applied_date", nullable = false)
    private LocalDate appliedDate;

    @Column(length = 1000)
    private String notes;

    protected Application() {
        // required by JPA
    }

    /**
     * A new application always starts at {@link ApplicationStatus#APPLIED}. The
     * status is not a constructor argument, so there is no way for a caller to
     * open an application at a later stage.
     */
    public Application(Company company, LocalDate appliedDate, String notes) {
        this.company = company;
        this.appliedDate = appliedDate;
        this.notes = notes;
        this.status = ApplicationStatus.APPLIED;
    }

    /**
     * Edits the descriptive fields. The status is deliberately absent — stage
     * changes are a separate operation with their own rules.
     */
    public void updateDetails(LocalDate appliedDate, String notes) {
        this.appliedDate = appliedDate;
        this.notes = notes;
    }

    /**
     * Moves the application to the next stage.
     *
     * <p>The rule is enforced here rather than in the service so that no code
     * path can reach an illegal stage: the field is private and this is the only
     * method that writes it.
     *
     * @throws InvalidStatusTransitionException if the pipeline does not allow the move
     */
    public void changeStatus(ApplicationStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(status, target);
        }
        this.status = target;
    }

    public Long getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDate getAppliedDate() {
        return appliedDate;
    }

    public String getNotes() {
        return notes;
    }
}
