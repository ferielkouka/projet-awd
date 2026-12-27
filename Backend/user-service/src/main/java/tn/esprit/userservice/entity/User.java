package tn.esprit.userservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Profil d'un compte StudHire. Le mot de passe et les rôles restent dans Keycloak.
 * Deux identifiants : id (numérique, utilisé par cv-service et ai-service comme studentId)
 * et keycloakId ("sub" du token, utilisé par application, interview et company-service).
 * Table "users" : "user" est un mot réservé en SQL.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "keycloak_id", nullable = false, unique = true, updatable = false)
    private String keycloakId;

    private String username;
    private String email;
    private String firstName;
    private String lastName;

    /** Copie du rôle Keycloak, mise à jour à chaque connexion. Les droits sont vérifiés sur le token. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus statut = UserStatus.ACTIF;

    /** Référence vers company-service (claim "companyId"), seulement pour une ENTREPRISE. */
    private Long companyId;

    // Champs modifiables par l'utilisateur
    private String phone;
    private String city;
    private String university;
    private String educationLevel;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected User() {
    }

    public User(String keycloakId) {
        this.keycloakId = keycloakId;
    }

    public Long getId() { return id; }
    public String getKeycloakId() { return keycloakId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public UserStatus getStatut() { return statut; }
    public void setStatut(UserStatus statut) { this.statut = statut; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getUniversity() { return university; }
    public void setUniversity(String university) { this.university = university; }

    public String getEducationLevel() { return educationLevel; }
    public void setEducationLevel(String educationLevel) { this.educationLevel = educationLevel; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}
