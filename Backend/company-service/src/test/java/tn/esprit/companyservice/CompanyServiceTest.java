package tn.esprit.companyservice;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CompanyServiceTest {
    private final CompanyRepository repo = mock(CompanyRepository.class);
    private final CompanyService service = new CompanyService(repo, mock(HistoryRepository.class),
            mock(ApplicationEventPublisher.class));
    private final CompanyRequest request = new CompanyRequest("ACME", null, null, null, null, null, null, null);

    @Test
    void refuseUnSecondProfil() {
        when(repo.existsByUserId("u1")).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> service.create("u1", request));
    }

    @Test
    void refuseLaModificationParUnAutre() {
        Company c = new Company();
        c.setUserId("u1");
        when(repo.findById(1L)).thenReturn(Optional.of(c));
        assertThrows(ResponseStatusException.class, () -> service.update(1L, "u2", request));
    }

    @Test
    void valideUneEntrepriseEnAttente() {
        when(repo.findById(1L)).thenReturn(Optional.of(new Company()));
        Company c = service.verify(1L, "admin", new VerificationRequest(VerificationStatus.VERIFIED, null));
        assertEquals(VerificationStatus.VERIFIED, c.getVerificationStatus());
    }
}
