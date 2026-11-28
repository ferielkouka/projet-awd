package tn.esprit.interviewservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.interviewservice.dto.FeedbackRequest;
import tn.esprit.interviewservice.dto.FeedbackResponse;
import tn.esprit.interviewservice.dto.InterviewRequest;
import tn.esprit.interviewservice.dto.InterviewResponse;
import tn.esprit.interviewservice.dto.StatusRequest;
import tn.esprit.interviewservice.service.FeedbackService;
import tn.esprit.interviewservice.service.InterviewService;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
@Tag(name = "Interviews", description = "Planification et suivi des entretiens")
public class InterviewController {

    private final InterviewService interviewService;
    private final FeedbackService feedbackService;

    @PostMapping
    @Operation(summary = "Planifier un entretien")
    public ResponseEntity<InterviewResponse> create(@Valid @RequestBody InterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.create(request));
    }

    @GetMapping
    @Operation(summary = "Lister tous les entretiens")
    public List<InterviewResponse> findAll() {
        return interviewService.getAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un entretien par id")
    public InterviewResponse findById(@PathVariable Long id) {
        return interviewService.getById(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Lister les entretiens d'un étudiant")
    public List<InterviewResponse> findByStudent(@PathVariable String studentId) {
        return interviewService.getByStudent(studentId);
    }

    @GetMapping("/application/{applicationId}")
    @Operation(summary = "Lister les entretiens d'une candidature")
    public List<InterviewResponse> findByApplication(@PathVariable Long applicationId) {
        return interviewService.getByApplication(applicationId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un entretien (seulement s'il est PLANIFIE)")
    public InterviewResponse update(@PathVariable Long id, @Valid @RequestBody InterviewRequest request) {
        return interviewService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Changer le statut : PLANIFIE -> REALISE ou ANNULE")
    public InterviewResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return interviewService.changeStatus(id, request.getStatut());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un entretien")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        interviewService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ===== Sous-ressource Feedback =====

    @PostMapping("/{id}/feedback")
    @Operation(summary = "Ajouter le feedback d'un entretien REALISE (un seul par entretien)")
    public ResponseEntity<FeedbackResponse> addFeedback(@PathVariable Long id, @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.create(id, request));
    }

    @GetMapping("/{id}/feedback")
    @Operation(summary = "Consulter le feedback d'un entretien")
    public FeedbackResponse getFeedback(@PathVariable Long id) {
        return feedbackService.getByInterview(id);
    }
}
