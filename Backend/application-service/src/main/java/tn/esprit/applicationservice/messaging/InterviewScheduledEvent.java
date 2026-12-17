package tn.esprit.applicationservice.messaging;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/** Événement interview.scheduled (doc : interviewId, applicationId, dateHeure). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InterviewScheduledEvent(
        Long interviewId,
        Long applicationId,
        @JsonAlias({"dateTime", "scheduledAt"}) LocalDateTime dateHeure
) {}
