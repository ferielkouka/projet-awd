package tn.esprit.userservice.service;

import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.userservice.client.CvDto;
import tn.esprit.userservice.client.CvServiceClient;
import tn.esprit.userservice.config.RabbitMQConfig;
import tn.esprit.userservice.dto.ProfileRequest;
import tn.esprit.userservice.dto.StatsResponse;
import tn.esprit.userservice.dto.UserResponse;
import tn.esprit.userservice.entity.Role;
import tn.esprit.userservice.entity.User;
import tn.esprit.userservice.entity.UserStatus;
import tn.esprit.userservice.exception.ConflictException;
import tn.esprit.userservice.exception.ResourceNotFoundException;
import tn.esprit.userservice.messaging.UserEvent;
import tn.esprit.userservice.repository.UserRepository;
import tn.esprit.userservice.security.CurrentUser;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class UserService {

    private final UserRepository users;
    private final CvServiceClient cvClient;
    private final ApplicationEventPublisher events;

    public UserService(UserRepository users, CvServiceClient cvClient, ApplicationEventPublisher events) {
        this.users = users;
        this.cvClient = cvClient;
        this.events = events;
    }

    // ---------- Utilisateur connecté ----------

    /** Profil de l'appelant : créé à la première connexion, puis synchronisé avec Keycloak. */
    public UserResponse me(CurrentUser current) {
        return UserResponse.from(sync(current));
    }

    public UserResponse updateMe(CurrentUser current, ProfileRequest request) {
        User user = sync(current);
        user.setPhone(request.phone());
        user.setCity(request.city());
        user.setUniversity(request.university());
        user.setEducationLevel(request.educationLevel());
        return UserResponse.from(users.save(user));
    }

    /** CV de l'étudiant connecté : appel synchrone à cv-service avec l'identifiant numérique. */
    public List<CvDto> myCvs(CurrentUser current) {
        return cvClient.findByStudent(sync(current).getId());
    }

    private User sync(CurrentUser current) {
        Optional<User> found = users.findByKeycloakId(current.keycloakId());
        User user = found.orElseGet(() -> new User(current.keycloakId()));
        if (user.getStatut() == UserStatus.SUSPENDU) {
            throw new AccessDeniedException("Ce compte est suspendu");
        }
        user.setUsername(current.username());
        user.setEmail(current.email());
        user.setFirstName(current.firstName());
        user.setLastName(current.lastName());
        user.setRole(current.role());
        user.setCompanyId(current.companyId());
        User saved = users.save(user);
        if (found.isEmpty()) {
            events.publishEvent(UserEvent.of(RabbitMQConfig.USER_REGISTERED, saved));
        }
        return saved;
    }

    // ---------- Consultation ----------

    /**
     * Soi-même et ADMIN : tout profil autorisé. ENTREPRISE : seulement les étudiants.
     * Sinon 404 et non 403, pour ne pas révéler qu'un compte existe.
     */
    @Transactional(readOnly = true)
    public UserResponse findById(String id, CurrentUser current) {
        User user = getUser(id);
        boolean allowed = current.role() == Role.ADMIN
                || user.getKeycloakId().equals(current.keycloakId())
                || (current.role() == Role.ENTREPRISE && user.getRole() == Role.ETUDIANT);
        if (!allowed) {
            throw notFound(id);
        }
        return UserResponse.from(user);
    }

    // ---------- Administration ----------

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(Role role, UserStatus statut) {
        return users.findAll((root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            if (role != null) {
                filters.add(cb.equal(root.get("role"), role));
            }
            if (statut != null) {
                filters.add(cb.equal(root.get("statut"), statut));
            }
            return cb.and(filters.toArray(new Predicate[0]));
        }, Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        Map<Role, Long> parRole = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            parRole.put(role, users.countByRole(role));
        }
        Map<UserStatus, Long> parStatut = new EnumMap<>(UserStatus.class);
        for (UserStatus statut : UserStatus.values()) {
            parStatut.put(statut, users.countByStatut(statut));
        }
        return new StatsResponse(users.count(), parRole, parStatut);
    }

    public UserResponse changeStatus(String id, UserStatus statut, CurrentUser current) {
        User user = getUser(id);
        refuseSelf(user, current);
        if (user.getStatut() != statut) {
            user.setStatut(statut);
            events.publishEvent(UserEvent.of(RabbitMQConfig.USER_STATUS_CHANGED, users.save(user)));
        }
        return UserResponse.from(user);
    }

    public void delete(String id, CurrentUser current) {
        User user = getUser(id);
        refuseSelf(user, current);
        users.delete(user);
    }

    private void refuseSelf(User user, CurrentUser current) {
        if (user.getKeycloakId().equals(current.keycloakId())) {
            throw new ConflictException("Un administrateur ne peut pas suspendre ou supprimer son propre compte");
        }
    }

    /** Accepte l'id numérique (cv-service, ai-service) ou l'UUID Keycloak (autres services). */
    private User getUser(String id) {
        Optional<User> user = id.matches("\\d{1,18}")
                ? users.findById(Long.valueOf(id))
                : users.findByKeycloakId(id);
        return user.orElseThrow(() -> notFound(id));
    }

    private ResourceNotFoundException notFound(String id) {
        return new ResourceNotFoundException("Utilisateur " + id + " introuvable");
    }
}
