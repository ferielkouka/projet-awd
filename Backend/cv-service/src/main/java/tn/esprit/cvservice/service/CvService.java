package tn.esprit.cvservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cvservice.dto.CvPatchRequest;
import tn.esprit.cvservice.dto.CvRequest;
import tn.esprit.cvservice.dto.CvResponse;
import tn.esprit.cvservice.dto.CvUpdateRequest;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.exception.ConflictException;
import tn.esprit.cvservice.exception.ResourceNotFoundException;
import tn.esprit.cvservice.mapper.CvMapper;
import tn.esprit.cvservice.messaging.CvEvent;
import tn.esprit.cvservice.messaging.RabbitMQConfig;
import tn.esprit.cvservice.repository.CvRepository;
import tn.esprit.cvservice.security.CvAccessGuard;

import java.util.List;

/**
 * Règles métier du CV Service.
 * Les méthodes retournent des DTO construits à l'intérieur de la transaction
 * (les compétences sont chargées paresseusement).
 * Les droits (propriétaire, recruteur, admin) sont vérifiés par {@link CvAccessGuard}.
 * Les événements cv.* partent sur RabbitMQ après le commit (voir CvEventPublisher).
 */
@Service
public class CvService {

    private static final Logger log = LoggerFactory.getLogger(CvService.class);

    private final CvRepository repository;
    private final PdfService pdfService;
    private final CvAccessGuard accessGuard;
    private final ApplicationEventPublisher events;

    public CvService(CvRepository repository, PdfService pdfService,
                     CvAccessGuard accessGuard, ApplicationEventPublisher events) {
        this.repository = repository;
        this.pdfService = pdfService;
        this.accessGuard = accessGuard;
        this.events = events;
    }

    @Transactional
    public CvResponse create(CvRequest request) {
        String studentId = accessGuard.resolveOwner(request.studentId());
        String title = request.title().trim();
        if (repository.existsByStudentIdAndTitleIgnoreCase(studentId, title)) {
            throw new ConflictException("L'étudiant " + studentId
                    + " possède déjà un CV intitulé « " + title + " »");
        }
        Cv cv = new Cv();
        cv.setStudentId(studentId);
        cv.setTitle(title);
        cv.setSummary(clean(request.summary()));
        cv.setEducation(clean(request.education()));
        cv.setExperience(clean(request.experience()));
        cv.setLanguages(clean(request.languages()));
        cv.setFileUrl(clean(request.fileUrl()));
        cv.replaceSkills(CvMapper.toSkills(request.skills()));

        Cv saved = repository.save(cv);
        events.publishEvent(CvEvent.of(RabbitMQConfig.CV_CREATED, saved));
        log.info("CV {} créé pour l'étudiant {}", saved.getId(), saved.getStudentId());
        return CvMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CvResponse get(Long id) {
        Cv cv = find(id);
        accessGuard.checkCanRead(cv);
        return CvMapper.toResponse(cv);
    }

    /**
     * Liste les CV, filtrés par étudiant si studentId est fourni.
     * Un étudiant ne voit que les siens ; recruteurs et admins voient tout.
     */
    @Transactional(readOnly = true)
    public List<CvResponse> list(String studentId) {
        String filter = accessGuard.resolveListFilter(studentId);
        List<Cv> cvs = filter == null
                ? repository.findAllByOrderByIdAsc()
                : repository.findByStudentIdOrderByIdAsc(filter);
        return cvs.stream().map(CvMapper::toResponse).toList();
    }

    /** PUT : remplace toute la représentation modifiable du CV. */
    @Transactional
    public CvResponse replace(Long id, CvUpdateRequest request) {
        Cv cv = find(id);
        accessGuard.checkCanWrite(cv);
        changeTitle(cv, request.title().trim());
        cv.setSummary(clean(request.summary()));
        cv.setEducation(clean(request.education()));
        cv.setExperience(clean(request.experience()));
        cv.setLanguages(clean(request.languages()));
        cv.setFileUrl(clean(request.fileUrl()));
        cv.replaceSkills(CvMapper.toSkills(request.skills()));
        log.info("CV {} remplacé", id);
        return saveChanges(cv);
    }

    /** PATCH : ne modifie que les champs présents dans la requête. */
    @Transactional
    public CvResponse patch(Long id, CvPatchRequest request) {
        Cv cv = find(id);
        accessGuard.checkCanWrite(cv);
        if (request.title() != null) {
            changeTitle(cv, request.title().trim());
        }
        if (request.summary() != null) {
            cv.setSummary(request.summary().trim());
        }
        if (request.education() != null) {
            cv.setEducation(request.education().trim());
        }
        if (request.experience() != null) {
            cv.setExperience(request.experience().trim());
        }
        if (request.languages() != null) {
            cv.setLanguages(request.languages().trim());
        }
        if (request.fileUrl() != null) {
            cv.setFileUrl(request.fileUrl().trim());
        }
        if (request.skills() != null) {
            cv.replaceSkills(CvMapper.toSkills(request.skills()));
        }
        log.info("CV {} modifié partiellement", id);
        return saveChanges(cv);
    }

    @Transactional
    public void delete(Long id) {
        Cv cv = find(id);
        accessGuard.checkCanWrite(cv);
        repository.delete(cv);
        events.publishEvent(CvEvent.of(RabbitMQConfig.CV_DELETED, cv));
        log.info("CV {} supprimé", id);
    }

    @Transactional(readOnly = true)
    public byte[] generatePdf(Long id) {
        Cv cv = find(id);
        accessGuard.checkCanRead(cv);
        return pdfService.generate(cv);
    }

    /** Écrit tout de suite en base : la réponse contient ainsi le nouvel updatedAt (@PreUpdate). */
    private CvResponse saveChanges(Cv cv) {
        repository.flush();
        events.publishEvent(CvEvent.of(RabbitMQConfig.CV_UPDATED, cv));
        return CvMapper.toResponse(cv);
    }

    private Cv find(Long id) {
        return repository.findById(id).orElseThrow(() -> ResourceNotFoundException.cv(id));
    }

    /** Change le titre en refusant un doublon pour le même étudiant (409). */
    private void changeTitle(Cv cv, String newTitle) {
        if (!newTitle.equalsIgnoreCase(cv.getTitle())
                && repository.existsByStudentIdAndTitleIgnoreCaseAndIdNot(cv.getStudentId(), newTitle, cv.getId())) {
            throw new ConflictException("L'étudiant " + cv.getStudentId()
                    + " possède déjà un CV intitulé « " + newTitle + " »");
        }
        cv.setTitle(newTitle);
    }

    private String clean(String value) {
        return value == null ? null : value.trim();
    }
}
