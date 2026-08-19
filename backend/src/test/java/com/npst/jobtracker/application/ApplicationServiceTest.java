package com.npst.jobtracker.application;

import com.npst.jobtracker.application.dto.ApplicationRequest;
import com.npst.jobtracker.application.dto.ApplicationResponse;
import com.npst.jobtracker.common.PageResponse;
import com.npst.jobtracker.common.ResourceNotFoundException;
import com.npst.jobtracker.company.Company;
import com.npst.jobtracker.company.CompanyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    private static final Long COMPANY_ID = 1L;
    private static final Long APPLICATION_ID = 5L;
    private static final LocalDate APPLIED_ON = LocalDate.of(2026, 8, 10);
    private static final Pageable PAGE = PageRequest.of(0, 10);

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private CompanyService companyService;

    @InjectMocks
    private ApplicationService applicationService;

    private final Company company = new Company("Acme", "Backend Engineer", "Bengaluru");
    private final ApplicationRequest request = new ApplicationRequest(APPLIED_ON, "referred");

    private Application applicationAt(ApplicationStatus stage) {
        Application application = new Application(company, APPLIED_ON, "referred");
        if (stage != ApplicationStatus.APPLIED) {
            application.changeStatus(ApplicationStatus.INTERVIEW);
            if (stage != ApplicationStatus.INTERVIEW) {
                application.changeStatus(stage);
            }
        }
        return application;
    }

    // --- create -------------------------------------------------------------

    @Test
    @DisplayName("a created application always opens at APPLIED")
    void createOpensAtApplied() {
        when(companyService.getOrThrow(COMPANY_ID)).thenReturn(company);
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(call -> call.getArgument(0));

        ApplicationResponse response = applicationService.create(COMPANY_ID, request);

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(response.nextStates()).containsExactly(ApplicationStatus.INTERVIEW);
        assertThat(response.appliedDate()).isEqualTo(APPLIED_ON);
    }

    @Test
    @DisplayName("creating under an unknown company is a not-found and saves nothing")
    void createRejectsAnUnknownCompany() {
        when(companyService.getOrThrow(COMPANY_ID))
                .thenThrow(new ResourceNotFoundException("Company", COMPANY_ID));

        assertThatThrownBy(() -> applicationService.create(COMPANY_ID, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(applicationRepository, never()).save(any());
    }

    // --- listing ------------------------------------------------------------

    @Test
    @DisplayName("listing for an unknown company is a not-found, not an empty page")
    void listingRejectsAnUnknownCompany() {
        when(companyService.getOrThrow(COMPANY_ID))
                .thenThrow(new ResourceNotFoundException("Company", COMPANY_ID));

        assertThatThrownBy(() -> applicationService.findByCompany(COMPANY_ID, null, PAGE))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(applicationRepository, never()).findByCompanyId(any(), any());
    }

    @Test
    @DisplayName("listing without a filter returns every stage")
    void listingWithoutAFilterQueriesAllStages() {
        Page<Application> page = new PageImpl<>(List.of(applicationAt(ApplicationStatus.APPLIED)));
        when(companyService.getOrThrow(COMPANY_ID)).thenReturn(company);
        when(applicationRepository.findByCompanyId(COMPANY_ID, PAGE)).thenReturn(page);

        PageResponse<ApplicationResponse> response =
                applicationService.findByCompany(COMPANY_ID, null, PAGE);

        assertThat(response.content()).hasSize(1);
        assertThat(response.totalElements()).isEqualTo(1);
        verify(applicationRepository, never()).findByCompanyIdAndStatus(any(), any(), any());
    }

    @Test
    @DisplayName("listing with a filter narrows the query to that stage")
    void listingWithAFilterNarrowsTheQuery() {
        Page<Application> page = new PageImpl<>(List.of(applicationAt(ApplicationStatus.INTERVIEW)));
        when(companyService.getOrThrow(COMPANY_ID)).thenReturn(company);
        when(applicationRepository.findByCompanyIdAndStatus(
                COMPANY_ID, ApplicationStatus.INTERVIEW, PAGE)).thenReturn(page);

        PageResponse<ApplicationResponse> response =
                applicationService.findByCompany(COMPANY_ID, ApplicationStatus.INTERVIEW, PAGE);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).status()).isEqualTo(ApplicationStatus.INTERVIEW);
        verify(applicationRepository, never()).findByCompanyId(any(), any());
    }

    // --- update -------------------------------------------------------------

    @Test
    @DisplayName("editing details leaves the stage untouched")
    void updateLeavesTheStageAlone() {
        Application application = applicationAt(ApplicationStatus.INTERVIEW);
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenAnswer(call -> call.getArgument(0));

        ApplicationResponse response = applicationService.update(APPLICATION_ID,
                new ApplicationRequest(LocalDate.of(2026, 8, 11), "after phone screen"));

        assertThat(response.status()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(response.appliedDate()).isEqualTo(LocalDate.of(2026, 8, 11));
        assertThat(response.notes()).isEqualTo("after phone screen");
    }

    @Test
    @DisplayName("updating an application that does not exist is a not-found")
    void updateRejectsAnUnknownId() {
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.update(APPLICATION_ID, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Application");

        verify(applicationRepository, never()).saveAndFlush(any());
    }

    // --- status changes -----------------------------------------------------

    @Test
    @DisplayName("a permitted stage change is persisted")
    void changeStatusPersistsAPermittedMove() {
        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(applicationAt(ApplicationStatus.APPLIED)));
        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenAnswer(call -> call.getArgument(0));

        ApplicationResponse response =
                applicationService.changeStatus(APPLICATION_ID, ApplicationStatus.INTERVIEW);

        assertThat(response.status()).isEqualTo(ApplicationStatus.INTERVIEW);
        assertThat(response.nextStates())
                .containsExactlyInAnyOrder(ApplicationStatus.OFFER, ApplicationStatus.REJECTED);
    }

    @Test
    @DisplayName("a stage change that skips a step is refused and nothing is persisted")
    void changeStatusRefusesToSkipAStage() {
        Application application = applicationAt(ApplicationStatus.APPLIED);
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        assertThatThrownBy(() ->
                applicationService.changeStatus(APPLICATION_ID, ApplicationStatus.OFFER))
                .isInstanceOf(InvalidStatusTransitionException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPLIED);
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("an application in a final stage cannot be moved")
    void changeStatusRefusesToLeaveAFinalStage() {
        when(applicationRepository.findById(APPLICATION_ID))
                .thenReturn(Optional.of(applicationAt(ApplicationStatus.OFFER)));

        assertThatThrownBy(() ->
                applicationService.changeStatus(APPLICATION_ID, ApplicationStatus.REJECTED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("final stage");

        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("changing the stage of an application that does not exist is a not-found")
    void changeStatusRejectsAnUnknownId() {
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                applicationService.changeStatus(APPLICATION_ID, ApplicationStatus.INTERVIEW))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- delete -------------------------------------------------------------

    @Test
    @DisplayName("deleting an application that does not exist is a not-found")
    void deleteRejectsAnUnknownId() {
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.delete(APPLICATION_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(applicationRepository, never()).delete(any());
    }

    @Test
    @DisplayName("deleting an existing application removes it")
    void deleteRemovesTheApplication() {
        Application application = applicationAt(ApplicationStatus.APPLIED);
        when(applicationRepository.findById(APPLICATION_ID)).thenReturn(Optional.of(application));

        applicationService.delete(APPLICATION_ID);

        verify(applicationRepository).delete(eq(application));
    }
}
