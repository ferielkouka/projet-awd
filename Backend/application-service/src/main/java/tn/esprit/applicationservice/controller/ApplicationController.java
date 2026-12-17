package tn.esprit.applicationservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.applicationservice.dto.*;
import tn.esprit.applicationservice.entity.ApplicationStatus;
import tn.esprit.applicationservice.service.ApplicationService;

import java.net.URI;
import java.util.List;

/**
 * API REST des candidatures. Ressource : /api/applications (pluriel, aucun verbe dans l'URI).
 * L'identité (studentId, recruteur) vient toujours du token, jamais du corps ni de l'URL.
 */
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Tag(name = "Candidatures", description = "Dépôt, suivi et traitement des candidatures")
public class ApplicationController {

    private static final String PROBLEM = "application/problem+json";

    private final ApplicationService applicationService;

    @PostMapping
    @Operation(summary = "Postuler à une offre (ETUDIANT)",
            description = "Vérifie par OpenFeign que l'offre est ouverte (offer-service) et que le CV appartient "
                    + "à l'étudiant (cv-service). Retourne 201 et l'en-tête Location.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Candidature créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Token absent ou invalide", content = @Content),
            @ApiResponse(responseCode = "403", description = "Pas étudiant, ou CV d'un autre étudiant", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Offre ou CV introuvable", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Offre fermée ou candidature déjà déposée", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "502", description = "Réponse illisible d'un service distant", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "503", description = "offer-service ou cv-service indisponible", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ApplicationResponse> submit(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = applicationService.submitApplication(request);
        return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister toutes les candidatures (ADMIN)", description = "Filtres facultatifs et combinables.")
    public List<ApplicationResponse> search(
            @Parameter(description = "Identifiant de l'étudiant") @RequestParam(required = false) String studentId,
            @Parameter(description = "Identifiant de l'offre") @RequestParam(required = false) Long offerId,
            @Parameter(description = "Statut") @RequestParam(name = "statut", required = false) ApplicationStatus status) {
        return applicationService.search(studentId, offerId, status);
    }

    @GetMapping("/me")
    @Operation(summary = "Mes candidatures (ETUDIANT connecté)")
    public List<ApplicationResponse> mine() {
        return applicationService.getMyApplications();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une candidature")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Candidature trouvée"),
            @ApiResponse(responseCode = "403", description = "Ni l'auteur, ni le recruteur de l'offre", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "404", description = "Candidature introuvable", content = @Content(mediaType = PROBLEM))
    })
    public ApplicationResponse get(@PathVariable Long id) {
        return applicationService.getApplication(id);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Historique des statuts d'une candidature")
    public List<StatusHistoryResponse> history(@PathVariable Long id) {
        return applicationService.getHistory(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Candidatures d'un étudiant (lui-même ou ADMIN)")
    public List<ApplicationResponse> byStudent(@PathVariable String studentId) {
        return applicationService.getStudentApplications(studentId);
    }

    @GetMapping("/offer/{offerId}")
    @Operation(summary = "Candidatures reçues pour une offre (recruteur de l'offre ou ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste (éventuellement vide)"),
            @ApiResponse(responseCode = "403", description = "Offre d'une autre entreprise", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "404", description = "Offre introuvable", content = @Content(mediaType = PROBLEM))
    })
    public List<ApplicationResponse> byOffer(@PathVariable Long offerId) {
        return applicationService.getOfferApplications(offerId);
    }

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @Operation(summary = "Changer le statut (ENTREPRISE propriétaire ou ADMIN)",
            description = "Transitions : PENDING→UNDER_REVIEW, UNDER_REVIEW→ACCEPTED|REJECTED. "
                    + "Publie application.status-changed (et application.accepted) via l'Outbox.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut modifié"),
            @ApiResponse(responseCode = "400", description = "Transition invalide", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "403", description = "Pas le recruteur de l'offre", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "404", description = "Candidature introuvable", content = @Content(mediaType = PROBLEM))
    })
    public ApplicationResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return applicationService.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Retirer sa candidature (ETUDIANT auteur)",
            description = "Passe le statut à WITHDRAWN (la candidature est conservée pour l'historique). "
                    + "Corps facultatif : { \"raison\": \"FOUND_ANOTHER_OPPORTUNITY\" }")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Candidature retirée"),
            @ApiResponse(responseCode = "400", description = "Déjà dans un statut final", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "403", description = "Pas l'auteur", content = @Content(mediaType = PROBLEM)),
            @ApiResponse(responseCode = "404", description = "Candidature introuvable", content = @Content(mediaType = PROBLEM))
    })
    public ResponseEntity<Void> withdraw(@PathVariable Long id,
                                         @RequestBody(required = false) WithdrawRequest request) {
        applicationService.withdrawApplication(id, request == null ? null : request.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une note interne (recruteur)", description = "Jamais visible par l'étudiant.")
    public NoteResponse addNote(@PathVariable Long id, @Valid @RequestBody NoteRequest request) {
        return applicationService.addNote(id, request);
    }

    @GetMapping("/{id}/notes")
    @Operation(summary = "Notes internes d'une candidature (recruteur)")
    public List<NoteResponse> notes(@PathVariable Long id) {
        return applicationService.getNotes(id);
    }
}
