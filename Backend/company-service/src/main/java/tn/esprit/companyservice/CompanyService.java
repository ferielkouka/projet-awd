package tn.esprit.companyservice;

import java.time.LocalDateTime;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Service @RequiredArgsConstructor @Transactional
public class CompanyService {
    private static final Map<VerificationStatus, Set<VerificationStatus>> ALLOWED = Map.of(
            VerificationStatus.PENDING, Set.of(VerificationStatus.VERIFIED, VerificationStatus.REJECTED),
            VerificationStatus.VERIFIED, Set.of(VerificationStatus.SUSPENDED),
            VerificationStatus.SUSPENDED, Set.of(VerificationStatus.VERIFIED),
            VerificationStatus.REJECTED, Set.of());

    private final CompanyRepository companies;
    private final HistoryRepository history;
    private final ApplicationEventPublisher events;

    public Company create(String userId, CompanyRequest r) {
        if (companies.existsByUserId(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous avez déjà un profil entreprise");
        }
        Company c = new Company();
        c.setUserId(userId);
        apply(r, c);
        return companies.save(c);
    }

    public Company update(Long id, String userId, CompanyRequest r) {
        Company c = get(id);
        if (!c.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce profil ne vous appartient pas");
        }
        apply(r, c);
        // une fiche rejetée et corrigée repart en validation
        if (c.getVerificationStatus() == VerificationStatus.REJECTED) {
            c.setVerificationStatus(VerificationStatus.PENDING);
        }
        return c;
    }

    public Company verify(Long id, String adminId, VerificationRequest r) {
        Company c = get(id);
        VerificationStatus old = c.getVerificationStatus();
        if (!ALLOWED.get(old).contains(r.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transition interdite : " + old + " vers " + r.status());
        }
        c.setVerificationStatus(r.status());
        LocalDateTime now = LocalDateTime.now();
        history.save(new CompanyVerificationHistory(null, id, adminId, old, r.status(), r.comment(), now));
        events.publishEvent(new CompanyEvent("company.status-changed", id, old, r.status(), now));
        if (r.status() == VerificationStatus.VERIFIED) {
            events.publishEvent(new CompanyEvent("company.verified", id, old, r.status(), now));
        }
        return c;
    }

    @Transactional(readOnly = true)
    public Company get(Long id) {
        return companies.findById(id).orElseThrow(() -> notFound());
    }

    @Transactional(readOnly = true)
    public Company mine(String userId) {
        return companies.findByUserId(userId).orElseThrow(() -> notFound());
    }

    @Transactional(readOnly = true)
    public List<Company> list(boolean admin) {
        return admin ? companies.findAll() : companies.findByVerificationStatus(VerificationStatus.VERIFIED);
    }

    @Transactional(readOnly = true)
    public List<CompanyVerificationHistory> history(Long id) {
        return history.findByCompanyIdOrderByChangedAtDesc(id);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Entreprise introuvable");
    }

    private void apply(CompanyRequest r, Company c) {
        c.setCompanyName(r.companyName().trim());
        c.setDescription(r.description());
        c.setIndustry(r.industry());
        c.setAddress(r.address());
        c.setWebsite(r.website());
        c.setLogoUrl(r.logoUrl());
        c.setEmail(r.email());
        c.setPhone(r.phone());
    }
}
