package tn.esprit.cvservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.cvservice.dto.CvPatchRequest;
import tn.esprit.cvservice.dto.CvRequest;
import tn.esprit.cvservice.dto.CvResponse;
import tn.esprit.cvservice.dto.SkillDto;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.entity.SkillLevel;
import tn.esprit.cvservice.exception.ConflictException;
import tn.esprit.cvservice.exception.ResourceNotFoundException;
import tn.esprit.cvservice.repository.CvRepository;
import tn.esprit.cvservice.security.CvAccessGuard;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CvServiceTest {

    private static final String STUDENT = "4d2441b7-2427-4002-9682-ef413c9978e7";

    @Mock
    private CvRepository repository;

    @Mock
    private CvAccessGuard accessGuard;

    @Mock
    private ApplicationEventPublisher events;

    private CvService service;

    @BeforeEach
    void setUp() {
        service = new CvService(repository, new PdfService(), accessGuard, events);
    }

    @Test
    void create_savesTheCvAndReturnsItsRepresentation() {
        CvRequest request = new CvRequest(STUDENT, "  CV Data  ", "Résumé", null, null, "Français", null,
                List.of(new SkillDto("Python", SkillLevel.ADVANCED)));
        when(accessGuard.resolveOwner(STUDENT)).thenReturn(STUDENT);
        when(repository.existsByStudentIdAndTitleIgnoreCase(STUDENT, "CV Data")).thenReturn(false);
        when(repository.save(any(Cv.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CvResponse response = service.create(request);

        assertEquals(STUDENT, response.studentId());
        assertEquals("CV Data", response.title());
        assertEquals(1, response.skills().size());
        assertEquals("Python", response.skills().get(0).skillName());
    }

    @Test
    void create_withDuplicateTitle_throwsConflictAndSavesNothing() {
        CvRequest request = new CvRequest(STUDENT, "CV Data", null, null, null, null, null, null);
        when(accessGuard.resolveOwner(STUDENT)).thenReturn(STUDENT);
        when(repository.existsByStudentIdAndTitleIgnoreCase(STUDENT, "CV Data")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create(request));

        verify(repository, never()).save(any(Cv.class));
    }

    @Test
    void get_withUnknownId_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.get(99L));
    }

    @Test
    void patch_changesOnlyTheProvidedFields() {
        Cv cv = existingCv();
        when(repository.findById(1L)).thenReturn(Optional.of(cv));
        when(repository.existsByStudentIdAndTitleIgnoreCaseAndIdNot(STUDENT, "Nouveau titre", 1L)).thenReturn(false);
        CvPatchRequest patch = new CvPatchRequest("Nouveau titre", null, null, null, null, null, null);

        CvResponse response = service.patch(1L, patch);

        assertEquals("Nouveau titre", response.title());
        assertEquals("Résumé initial", response.summary());
    }

    @Test
    void patch_withTitleUsedByAnotherCv_throwsConflict() {
        Cv cv = existingCv();
        when(repository.findById(1L)).thenReturn(Optional.of(cv));
        when(repository.existsByStudentIdAndTitleIgnoreCaseAndIdNot(STUDENT, "Autre CV", 1L)).thenReturn(true);
        CvPatchRequest patch = new CvPatchRequest("Autre CV", null, null, null, null, null, null);

        assertThrows(ConflictException.class, () -> service.patch(1L, patch));
    }

    @Test
    void delete_withUnknownId_throwsNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.delete(5L));

        verify(repository, never()).delete(any(Cv.class));
    }

    private Cv existingCv() {
        Cv cv = new Cv();
        cv.setId(1L);
        cv.setStudentId(STUDENT);
        cv.setTitle("Ancien titre");
        cv.setSummary("Résumé initial");
        return cv;
    }
}
