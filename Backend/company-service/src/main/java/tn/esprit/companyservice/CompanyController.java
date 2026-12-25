package tn.esprit.companyservice;

import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@RestController @RequestMapping("/api/companies") @RequiredArgsConstructor
public class CompanyController {
    private final CompanyService service;

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CompanyResponse create(@Valid @RequestBody CompanyRequest r, Authentication auth) {
        return CompanyResponse.from(service.create(auth.getName(), r));
    }

    @GetMapping
    public List<CompanyResponse> list(Authentication auth) {
        return service.list(isAdmin(auth)).stream().map(CompanyResponse::from).toList();
    }

    @GetMapping("/me")
    public CompanyResponse me(Authentication auth) {
        return CompanyResponse.from(service.mine(auth.getName()));
    }

    @GetMapping("/{id}")
    public CompanyResponse get(@PathVariable Long id, Authentication auth) {
        Company c = service.get(id);
        boolean visible = c.getVerificationStatus() == VerificationStatus.VERIFIED || isAdmin(auth)
                || (auth != null && c.getUserId().equals(auth.getName()));
        if (!visible) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Entreprise introuvable");
        }
        return CompanyResponse.from(c);
    }

    @PutMapping("/{id}")
    public CompanyResponse update(@PathVariable Long id, @Valid @RequestBody CompanyRequest r, Authentication auth) {
        return CompanyResponse.from(service.update(id, auth.getName(), r));
    }

    @PutMapping("/{id}/verification")
    public CompanyResponse verify(@PathVariable Long id, @Valid @RequestBody VerificationRequest r, Authentication auth) {
        return CompanyResponse.from(service.verify(id, auth.getName(), r));
    }

    @GetMapping("/{id}/verification")
    public Map<String, Object> status(@PathVariable Long id) {
        return Map.of("companyId", id, "status", service.get(id).getVerificationStatus());
    }

    @GetMapping("/{id}/history")
    public List<CompanyVerificationHistory> history(@PathVariable Long id) {
        return service.history(id);
    }

    private static boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
