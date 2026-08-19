package com.npst.jobtracker.company;

import com.npst.jobtracker.application.ApplicationRepository;
import com.npst.jobtracker.common.ConflictException;
import com.npst.jobtracker.common.ResourceNotFoundException;
import com.npst.jobtracker.company.dto.CompanyRequest;
import com.npst.jobtracker.company.dto.CompanyResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Business rules for companies, with the repositories mocked. No Spring context
 * and no database — the assertions are about the decisions the service makes.
 */
@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    private static final Long COMPANY_ID = 1L;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @InjectMocks
    private CompanyService companyService;

    private final CompanyRequest request =
            new CompanyRequest("Acme", "Backend Engineer", "Bengaluru");

    private Company existingCompany() {
        return new Company("Acme", "Backend Engineer", "Bengaluru");
    }

    // --- create -------------------------------------------------------------

    @Test
    @DisplayName("creating a company saves it and returns the mapped response")
    void createSavesTheCompany() {
        when(companyRepository.existsByNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                anyString(), anyString(), anyString())).thenReturn(false);
        when(companyRepository.save(any(Company.class))).thenAnswer(call -> call.getArgument(0));

        CompanyResponse response = companyService.create(request);

        assertThat(response.name()).isEqualTo("Acme");
        assertThat(response.role()).isEqualTo("Backend Engineer");
        assertThat(response.location()).isEqualTo("Bengaluru");
        verify(companyRepository).save(any(Company.class));
    }

    @Test
    @DisplayName("creating a duplicate is refused and nothing is saved")
    void createRejectsADuplicate() {
        when(companyRepository.existsByNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                anyString(), anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> companyService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        verify(companyRepository, never()).save(any());
    }

    // --- read ---------------------------------------------------------------

    @Test
    @DisplayName("reading a company that does not exist is a not-found")
    void findByIdRejectsAnUnknownId() {
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> companyService.findById(COMPANY_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Company")
                .hasMessageContaining("1");
    }

    // --- update -------------------------------------------------------------

    @Test
    @DisplayName("an update that would duplicate another company is refused")
    void updateRejectsADuplicate() {
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(existingCompany()));
        when(companyRepository.existsByIdNotAndNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                anyLong(), anyString(), anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> companyService.update(COMPANY_ID, request))
                .isInstanceOf(ConflictException.class);

        verify(companyRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("an update applies the new values")
    void updateAppliesTheNewValues() {
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(existingCompany()));
        when(companyRepository.existsByIdNotAndNameIgnoreCaseAndRoleIgnoreCaseAndLocationIgnoreCase(
                anyLong(), anyString(), anyString(), anyString())).thenReturn(false);
        when(companyRepository.saveAndFlush(any(Company.class)))
                .thenAnswer(call -> call.getArgument(0));

        CompanyResponse response = companyService.update(COMPANY_ID,
                new CompanyRequest("Acme", "Senior Backend Engineer", "Pune"));

        assertThat(response.role()).isEqualTo("Senior Backend Engineer");
        assertThat(response.location()).isEqualTo("Pune");
    }

    // --- delete -------------------------------------------------------------

    @Test
    @DisplayName("a company with no applications is deleted directly")
    void deleteRemovesACompanyWithoutApplications() {
        Company company = existingCompany();
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(company));
        when(applicationRepository.existsByCompanyId(COMPANY_ID)).thenReturn(false);

        companyService.delete(COMPANY_ID, false);

        verify(companyRepository).delete(company);
        verify(applicationRepository, never()).deleteByCompanyId(anyLong());
    }

    @Test
    @DisplayName("deleting a company that still has applications is refused")
    void deleteRefusesWhenApplicationsExist() {
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(existingCompany()));
        when(applicationRepository.existsByCompanyId(COMPANY_ID)).thenReturn(true);

        assertThatThrownBy(() -> companyService.delete(COMPANY_ID, false))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("cascade=true");

        // Neither the company nor its applications may be touched.
        verify(companyRepository, never()).delete(any());
        verify(applicationRepository, never()).deleteByCompanyId(anyLong());
    }

    @Test
    @DisplayName("cascading removes the applications before the company")
    void deleteCascadesToApplications() {
        Company company = existingCompany();
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(company));
        when(applicationRepository.existsByCompanyId(COMPANY_ID)).thenReturn(true);

        companyService.delete(COMPANY_ID, true);

        var order = org.mockito.Mockito.inOrder(applicationRepository, companyRepository);
        order.verify(applicationRepository).deleteByCompanyId(COMPANY_ID);
        order.verify(companyRepository).delete(company);
    }

    @Test
    @DisplayName("deleting a company that does not exist is a not-found")
    void deleteRejectsAnUnknownId() {
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> companyService.delete(COMPANY_ID, true))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(applicationRepository, never()).deleteByCompanyId(anyLong());
    }

    // --- shared lookup ------------------------------------------------------

    @Test
    @DisplayName("getOrThrow returns the company when it exists")
    void getOrThrowReturnsTheCompany() {
        Company company = existingCompany();
        when(companyRepository.findById(COMPANY_ID)).thenReturn(Optional.of(company));

        assertThat(companyService.getOrThrow(COMPANY_ID)).isSameAs(company);
    }
}
