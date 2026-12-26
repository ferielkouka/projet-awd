package tn.esprit.userservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.userservice.client.CvDto;
import tn.esprit.userservice.dto.ProfileRequest;
import tn.esprit.userservice.dto.StatsResponse;
import tn.esprit.userservice.dto.StatusRequest;
import tn.esprit.userservice.dto.UserResponse;
import tn.esprit.userservice.entity.Role;
import tn.esprit.userservice.entity.UserStatus;
import tn.esprit.userservice.security.CurrentUser;
import tn.esprit.userservice.service.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Utilisateurs", description = "Profils des comptes ; mots de passe et rôles restent dans Keycloak")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/me")
    @Operation(summary = "Mon profil", description = "Créé à la première connexion à partir du token Keycloak")
    public UserResponse me(Authentication auth) {
        return service.me(CurrentUser.from(auth));
    }

    @PutMapping("/me")
    @Operation(summary = "Modifier mon profil")
    public UserResponse updateMe(Authentication auth, @Valid @RequestBody ProfileRequest request) {
        return service.updateMe(CurrentUser.from(auth), request);
    }

    @GetMapping("/me/cvs")
    @PreAuthorize("hasRole('ETUDIANT')")
    @Operation(summary = "Mes CV", description = "Appel synchrone OpenFeign vers cv-service (503 s'il est arrêté)")
    public List<CvDto> myCvs(Authentication auth) {
        return service.myCvs(CurrentUser.from(auth));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Un profil", description = "id numérique ou UUID Keycloak. "
            + "Accès : soi-même, ADMIN, ou ENTREPRISE pour un étudiant ; sinon 404")
    public UserResponse findById(@PathVariable("id") String id, Authentication auth) {
        return service.findById(id, CurrentUser.from(auth));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lister les comptes (ADMIN)", description = "Filtres facultatifs : role, statut")
    public List<UserResponse> findAll(@RequestParam(name = "role", required = false) Role role,
                                      @RequestParam(name = "statut", required = false) UserStatus statut) {
        return service.findAll(role, statut);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Statistiques des comptes (ADMIN)")
    public StatsResponse stats() {
        return service.stats();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Suspendre ou réactiver un compte (ADMIN)")
    public UserResponse changeStatus(@PathVariable("id") String id, @Valid @RequestBody StatusRequest request,
                                     Authentication auth) {
        return service.changeStatus(id, request.statut(), CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un profil (ADMIN)", description = "Le compte Keycloak n'est pas supprimé")
    public void delete(@PathVariable("id") String id, Authentication auth) {
        service.delete(id, CurrentUser.from(auth));
    }
}
