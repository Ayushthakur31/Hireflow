package com.hireflow.interview.repository;

import com.hireflow.interview.entity.InterviewFeedback;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewFeedbackRepository extends JpaRepository<InterviewFeedback, Long> {

    @EntityGraph(attributePaths = {"submittedByUser"})
    List<InterviewFeedback> findByInterviewIdOrderByCreatedAtDesc(Long interviewId);

    Optional<InterviewFeedback> findByInterviewIdAndSubmittedByUserId(Long interviewId, Long userId);
}
