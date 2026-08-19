package com.npst.jobtracker.application;

import com.npst.jobtracker.company.Company;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The entity owns the pipeline rule, so these cover it directly: no service, no
 * mocks, nothing between the assertion and the invariant.
 */
class ApplicationTest {

    private static final LocalDate APPLIED_ON = LocalDate.of(2026, 8, 10);

    private Application newApplication() {
        return new Application(new Company("Acme", "Backend Engineer", "Bengaluru"),
                APPLIED_ON, "referred");
    }

    @Test
    @DisplayName("a new application starts at APPLIED")
    void newApplicationStartsAsApplied() {
        assertThat(newApplication().getStatus()).isEqualTo(ApplicationStatus.APPLIED);
    }

    @Test
    @DisplayName("a permitted move updates the stage")
    void legalTransitionMovesTheStage() {
        Application application = newApplication();

        application.changeStatus(ApplicationStatus.INTERVIEW);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.INTERVIEW);

        application.changeStatus(ApplicationStatus.OFFER);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.OFFER);
    }

    @Test
    @DisplayName("skipping a stage is rejected and leaves the stage untouched")
    void skippingAStageIsRejected() {
        Application application = newApplication();

        assertThatThrownBy(() -> application.changeStatus(ApplicationStatus.OFFER))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("APPLIED")
                .hasMessageContaining("OFFER")
                .hasMessageContaining("INTERVIEW");   // names the move that would have worked

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
    }

    @Test
    @DisplayName("a final stage cannot be left")
    void finalStageCannotBeLeft() {
        Application application = newApplication();
        application.changeStatus(ApplicationStatus.INTERVIEW);
        application.changeStatus(ApplicationStatus.OFFER);

        assertThatThrownBy(() -> application.changeStatus(ApplicationStatus.REJECTED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("final stage");

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.OFFER);
    }

    @Test
    @DisplayName("changing to the stage already held is rejected")
    void sameStageIsRejected() {
        Application application = newApplication();

        assertThatThrownBy(() -> application.changeStatus(ApplicationStatus.APPLIED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("already APPLIED");
    }

    @Test
    @DisplayName("editing details never changes the stage")
    void updatingDetailsLeavesTheStageAlone() {
        Application application = newApplication();
        application.changeStatus(ApplicationStatus.INTERVIEW);

        application.updateDetails(LocalDate.of(2026, 8, 11), "after phone screen");

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(application.getAppliedDate()).isEqualTo(LocalDate.of(2026, 8, 11));
        assertThat(application.getNotes()).isEqualTo("after phone screen");
    }
}
