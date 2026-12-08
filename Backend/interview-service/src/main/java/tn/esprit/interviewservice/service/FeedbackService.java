package tn.esprit.interviewservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.dto.FeedbackRequest;
import tn.esprit.interviewservice.dto.FeedbackResponse;
import tn.esprit.interviewservice.entity.Feedback;
import tn.esprit.interviewservice.entity.Interview;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.exception.BusinessException;
import tn.esprit.interviewservice.exception.ConflictException;
import tn.esprit.interviewservice.exception.ResourceNotFoundException;
import tn.esprit.interviewservice.repository.FeedbackRepository;
import tn.esprit.interviewservice.repository.InterviewRepository;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final InterviewRepository interviewRepository;

    // Ajouter le feedback de l'entreprise apres l'entretien
    public FeedbackResponse create(Long interviewId, FeedbackRequest request) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Entretien " + interviewId + " introuvable"));

        // Regle 1 : feedback seulement si l'entretien a eu lieu
        if (interview.getStatut() != InterviewStatus.REALISE) {
            throw new BusinessException("Feedback impossible : l'entretien est " + interview.getStatut()
                    + " (il doit etre REALISE)");
        }
        // Regle 2 : un seul feedback par entretien
        if (feedbackRepository.existsByInterviewId(interviewId)) {
            throw new ConflictException("Un feedback existe deja pour l'entretien " + interviewId);
        }

        Feedback feedback = new Feedback();
        feedback.setNote(request.getNote());
        feedback.setCommentaire(request.getCommentaire());
        feedback.setDecision(request.getDecision());
        feedback.setInterview(interview);
        return toResponse(feedbackRepository.save(feedback));
    }

    // Consulter le feedback d'un entretien
    public FeedbackResponse getByInterview(Long interviewId) {
        Feedback feedback = feedbackRepository.findByInterviewId(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun feedback pour l'entretien " + interviewId));
        return toResponse(feedback);
    }

    private FeedbackResponse toResponse(Feedback f) {
        return FeedbackResponse.builder()
                .id(f.getId())
                .interviewId(f.getInterview().getId())
                .note(f.getNote())
                .commentaire(f.getCommentaire())
                .decision(f.getDecision())
                .dateCreation(f.getDateCreation())
                .build();
    }
}
