package com.hireflow.application.service;

import com.hireflow.entity.ApplicationStatus;
import com.hireflow.exception.InvalidStateTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic finite-state transition rules for job applications.
 */
@Component
public class ApplicationStatusValidator {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> RECRUITER_TRANSITIONS =
            new EnumMap<>(ApplicationStatus.class);

    static {
        RECRUITER_TRANSITIONS.put(
                ApplicationStatus.APPLIED,
                EnumSet.of(
                        ApplicationStatus.UNDER_REVIEW,
                        ApplicationStatus.SHORTLISTED,
                        ApplicationStatus.INTERVIEW_SCHEDULED,
                        ApplicationStatus.REJECTED));
        RECRUITER_TRANSITIONS.put(
                ApplicationStatus.UNDER_REVIEW,
                EnumSet.of(
                        ApplicationStatus.SHORTLISTED,
                        ApplicationStatus.INTERVIEW_SCHEDULED,
                        ApplicationStatus.REJECTED));
        RECRUITER_TRANSITIONS.put(
                ApplicationStatus.SHORTLISTED,
                EnumSet.of(
                        ApplicationStatus.INTERVIEW_SCHEDULED,
                        ApplicationStatus.SELECTED,
                        ApplicationStatus.REJECTED));
        RECRUITER_TRANSITIONS.put(
                ApplicationStatus.INTERVIEW_SCHEDULED,
                EnumSet.of(
                        ApplicationStatus.SELECTED,
                        ApplicationStatus.REJECTED));
        RECRUITER_TRANSITIONS.put(ApplicationStatus.SELECTED, EnumSet.noneOf(ApplicationStatus.class));
        RECRUITER_TRANSITIONS.put(ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class));
        RECRUITER_TRANSITIONS.put(ApplicationStatus.WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));
    }

    public void validateRecruiterTransition(ApplicationStatus current, ApplicationStatus target) {
        if (current == target) {
            throw new InvalidStateTransitionException("Application is already in status " + current);
        }
        Set<ApplicationStatus> allowed = RECRUITER_TRANSITIONS.getOrDefault(current, Set.of());
        if (!allowed.contains(target)) {
            throw new InvalidStateTransitionException(
                    "Invalid status transition from " + current + " to " + target);
        }
    }

    public void validateCandidateWithdrawal(ApplicationStatus current) {
        if (current == ApplicationStatus.WITHDRAWN) {
            throw new InvalidStateTransitionException("Application has already been withdrawn");
        }
        if (current == ApplicationStatus.SELECTED || current == ApplicationStatus.REJECTED) {
            throw new InvalidStateTransitionException(
                    "Cannot withdraw an application that is already " + current);
        }
    }
}
