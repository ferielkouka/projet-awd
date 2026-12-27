package tn.esprit.cvservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cvservice.config.OpenApiConfig;
import tn.esprit.cvservice.dto.CvPatchRequest;
import tn.esprit.cvservice.dto.CvRequest;
import tn.esprit.cvservice.dto.CvResponse;
import tn.esprit.cvservice.dto.CvUpdateRequest;
import tn.esprit.cvservice.service.CvService;

import java.net.URI;
import java.util.List;

/**
 * API REST des CV. Ressource : /api/cvs (nom au pluriel, aucun verbe dans l'URI).
 * Sans état : aucune session côté serveur.
 */
@RestController
@RequestMapping("/api/cvs")
@Tag(name = "CV", description = "Gestion des CV des étudiants")
@SecurityRequirement(name = OpenApiConfig.BEARER)
@ApiResponses({
        @ApiResponse(responseCode = "401", description = "Token absent, expiré ou invalide",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "403", description = "Rôle insuffisant, ou CV d'un autre étudiant",
                content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
})
public class CvController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final CvService service;

    public CvController(CvService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Créer un CV",
            description = "Retourne 201 Created et l'en-tête Location. Le propriétaire est l'étudiant du token ; "
                    + "studentId n'est obligatoire que pour un ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "CV créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "L'étudiant possède déjà un CV avec ce titre",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CvResponse> create(@Valid @RequestBody CvRequest request) {
        CvResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/cvs/" + created.id())).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les CV",
            description = "Étudiant : ses propres CV. Recruteur / admin : tous, avec filtre optionnel ?studentId={uuid}.")
    @ApiResponse(responseCode = "200", description = "Liste des CV (éventuellement vide)")
    public List<CvResponse> list(
            @Parameter(description = "Identifiant Keycloak de l'étudiant (UUID, claim « sub » du token)")
            @RequestParam(name = "studentId", required = false) String studentId) {
        return service.list(studentId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un CV")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CV trouvé"),
            @ApiResponse(responseCode = "404", description = "CV introuvable",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public CvResponse get(@PathVariable("id") Long id) {
        return service.get(id);
    }

    @GetMapping("/student/{studentId}")
    @Operation(summary = "Lister les CV d'un étudiant",
            description = "Endpoint du contrat d'équipe, équivalent à GET /api/cvs?studentId={studentId}.")
    @ApiResponse(responseCode = "200", description = "Liste des CV de l'étudiant (éventuellement vide)")
    public List<CvResponse> byStudent(@PathVariable("studentId") String studentId) {
        return service.list(studentId);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Remplacer un CV (PUT)",
            description = "Remplacement complet : un champ omis est remis à vide. studentId n'est pas modifiable.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CV remplacé"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "CV introuvable",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Titre déjà utilisé par un autre CV du même étudiant",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public CvResponse replace(@PathVariable("id") Long id, @Valid @RequestBody CvUpdateRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Modifier partiellement un CV (PATCH)",
            description = "Seuls les champs envoyés sont modifiés ; « skills » remplace toute la liste s'il est fourni.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CV modifié"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "CV introuvable",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Titre déjà utilisé par un autre CV du même étudiant",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public CvResponse patch(@PathVariable("id") Long id, @Valid @RequestBody CvPatchRequest request) {
        return service.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un CV")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "CV supprimé, aucun contenu"),
            @ApiResponse(responseCode = "404", description = "CV introuvable",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Télécharger le CV en PDF")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fichier PDF",
                    content = @Content(mediaType = MediaType.APPLICATION_PDF_VALUE)),
            @ApiResponse(responseCode = "404", description = "CV introuvable",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<byte[]> download(@PathVariable("id") Long id) {
        byte[] pdf = service.generatePdf(id);
        ContentDisposition disposition = ContentDisposition.attachment().filename("cv-" + id + ".pdf").build();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentLength(pdf.length)
                .body(pdf);
    }
}
