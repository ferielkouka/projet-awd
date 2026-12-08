package tn.esprit.offerservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.offerservice.dto.OfferRequest;
import tn.esprit.offerservice.dto.OfferResponse;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.service.OfferService;

import java.util.List;

@RestController
@RequestMapping("/api/offers")
@RequiredArgsConstructor
@Tag(name = "Offers", description = "Gestion des offres de stage et d'emploi")
public class OfferController {

    private final OfferService offerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Publier une offre",
            description = "Crée une offre ACTIVE ; la date de publication est la date du jour.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Offre créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides")
    })
    public OfferResponse create(@Valid @RequestBody OfferRequest request) {
        return offerService.create(request);
    }

    @GetMapping
    @Operation(summary = "Lister les offres visibles",
            description = "Offres ACTIVE dont la date limite n'est pas dépassée.")
    public List<OfferResponse> findAll() {
        return offerService.findVisibleOffers();
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher et filtrer les offres visibles",
            description = "Tous les paramètres sont facultatifs et combinables.")
    public List<OfferResponse> search(
            @Parameter(description = "INTERNSHIP ou JOB") @RequestParam(required = false) OfferType type,
            @Parameter(description = "Domaine (recherche partielle)") @RequestParam(required = false) String domain,
            @Parameter(description = "Localisation (recherche partielle)") @RequestParam(required = false) String location,
            @Parameter(description = "Compétence demandée (recherche partielle)") @RequestParam(required = false) String skill,
            @Parameter(description = "Niveau d'étude (recherche partielle)") @RequestParam(required = false) String educationLevel,
            @Parameter(description = "Mot-clé dans le titre ou la description") @RequestParam(required = false) String keyword) {
        return offerService.search(type, domain, location, skill, educationLevel, keyword);
    }

    @GetMapping("/company/{companyId}")
    @Operation(summary = "Lister les offres d'une entreprise",
            description = "Toutes les offres de l'entreprise, quel que soit leur statut.")
    public List<OfferResponse> findByCompany(@PathVariable Long companyId) {
        return offerService.findByCompany(companyId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter les détails d'une offre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Offre trouvée"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable")
    })
    public OfferResponse findById(@PathVariable Long id) {
        return offerService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une offre",
            description = "Le companyId du corps doit correspondre au propriétaire de l'offre.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Offre modifiée"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "403", description = "L'offre appartient à une autre entreprise"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable")
    })
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return offerService.update(id, request);
    }

    @PutMapping("/{id}/close")
    @Operation(summary = "Clôturer une offre",
            description = "Passe le statut à CLOSED : l'offre n'est plus visible du public.")
    public OfferResponse close(@PathVariable Long id) {
        return offerService.close(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une offre")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Offre supprimée"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable")
    })
    public void delete(@PathVariable Long id) {
        offerService.delete(id);
    }
}
