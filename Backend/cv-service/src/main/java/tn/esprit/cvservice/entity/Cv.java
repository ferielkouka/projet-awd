package tn.esprit.cvservice.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CV d'un étudiant.
 * <p>
 * {@code studentId} est l'identifiant Keycloak de l'étudiant (claim « sub », un UUID).
 * C'est une simple référence : aucune clé étrangère vers la base d'un autre service
 * (Database per Service).
 */
@Entity
@Table(name = "cv",
        indexes = @Index(name = "idx_cv_student_id", columnList = "student_id"),
        uniqueConstraints = @UniqueConstraint(name = "uk_cv_student_title", columnNames = {"student_id", "title"}))
public class Cv {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false, length = 64)
    private String studentId;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 2000)
    private String summary;

    @Column(length = 4000)
    private String education;

    @Column(length = 4000)
    private String experience;

    @Column(length = 255)
    private String languages;

    /** Référence éventuelle vers un PDF stocké ailleurs (stockage de fichiers). */
    @Column(name = "file_url", length = 500)
    private String fileUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "cv", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<CvSkill> skills = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /** Ajoute une compétence en maintenant les deux côtés de la relation. */
    public void addSkill(CvSkill skill) {
        skill.setCv(this);
        skills.add(skill);
    }

    /** Remplace toutes les compétences du CV (les anciennes sont supprimées). */
    public void replaceSkills(List<CvSkill> newSkills) {
        skills.clear();
        if (newSkills != null) {
            newSkills.forEach(this::addSkill);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getExperience() {
        return experience;
    }

    public void setExperience(String experience) {
        this.experience = experience;
    }

    public String getLanguages() {
        return languages;
    }

    public void setLanguages(String languages) {
        this.languages = languages;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<CvSkill> getSkills() {
        return skills;
    }
}
