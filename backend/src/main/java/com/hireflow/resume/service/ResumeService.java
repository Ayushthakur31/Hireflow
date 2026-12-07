package com.hireflow.resume.service;

import com.hireflow.application.repository.ApplicationRepository;
import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.candidate.service.CandidateService;
import com.hireflow.config.StorageProperties;
import com.hireflow.entity.Role;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.FileStorageException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.resume.dto.ResumeDto;
import com.hireflow.resume.entity.Resume;
import com.hireflow.resume.mapper.ResumeMapper;
import com.hireflow.resume.repository.ResumeRepository;
import com.hireflow.resume.storage.StorageService;
import com.hireflow.security.SecurityUtils;
import com.hireflow.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private static final String PDF_MIME = "application/pdf";
    private static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(PDF_MIME, DOCX_MIME);

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;
    private final CandidateService candidateService;
    private final RecruiterRepository recruiterRepository;
    private final ApplicationRepository applicationRepository;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final ResumeMapper resumeMapper;

    @Transactional
    public ResumeDto uploadResume(MultipartFile file, boolean setAsPrimary) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file is required and cannot be empty");
        }
        if (file.getSize() > storageProperties.getMaxFileSizeBytes()) {
            throw new BadRequestException("Resume exceeds maximum allowed size of "
                    + (storageProperties.getMaxFileSizeBytes() / (1024 * 1024)) + " MB");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume");
        String extension = extractAndValidateExtension(originalFilename);
        String contentType = validateMimeAndMagicBytes(file, extension);

        Candidate candidate = candidateService.getCurrentCandidate();
        StorageService.StoredFile stored = storageService.store(
                file,
                "candidate-" + candidate.getId(),
                extension);

        List<Resume> existing = resumeRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(candidate.getId());
        boolean makeActive = setAsPrimary || existing.isEmpty();
        if (makeActive) {
            for (Resume old : existing) {
                if (old.isActive()) {
                    old.setActive(false);
                    resumeRepository.save(old);
                }
            }
        }

        Resume resume = Resume.builder()
                .candidate(candidate)
                .originalFilename(sanitizeFilename(originalFilename))
                .storedFilename(stored.storedFilename())
                .storageKey(stored.storageKey())
                .contentType(contentType)
                .fileSizeBytes(stored.sizeBytes())
                .checksumSha256(stored.checksumSha256())
                .isActive(makeActive)
                .build();
        resume = resumeRepository.save(resume);

        if (makeActive) {
            candidate.setActiveResumeId(resume.getId());
            candidateRepository.save(candidate);
        }

        return resumeMapper.toDto(resume);
    }

    @Transactional(readOnly = true)
    public List<ResumeDto> getMyResumes() {
        Candidate candidate = candidateService.getCurrentCandidate();
        return resumeRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(candidate.getId())
                .stream()
                .map(resumeMapper::toDto)
                .toList();
    }

    @Transactional
    public ResumeDto setPrimaryResume(Long resumeId) {
        Candidate candidate = candidateService.getCurrentCandidate();
        Resume target = resumeRepository.findByIdAndCandidateId(resumeId, candidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        List<Resume> all = resumeRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(candidate.getId());
        for (Resume item : all) {
            boolean shouldBeActive = item.getId().equals(resumeId);
            if (item.isActive() != shouldBeActive) {
                item.setActive(shouldBeActive);
                resumeRepository.save(item);
            }
        }
        candidate.setActiveResumeId(target.getId());
        candidateRepository.save(candidate);

        return resumeMapper.toDto(target);
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));
        authorizeDownload(resume);
        Resource resource = storageService.loadAsResource(resume.getStorageKey());
        return new ResumeDownload(resume, resource);
    }

    @Transactional
    public void deleteResume(Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() != Role.ADMIN
                && !resume.getCandidate().getUser().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("You are not authorized to delete this resume");
        }

        if (applicationRepository.existsByResumeId(resumeId)) {
            throw new BadRequestException(
                    "Cannot delete a resume attached to submitted applications; upload a new resume as primary instead");
        }

        Candidate candidate = resume.getCandidate();
        boolean wasActive = resume.isActive();
        String storageKey = resume.getStorageKey();

        resumeRepository.delete(resume);
        resumeRepository.flush();
        storageService.delete(storageKey);

        if (wasActive) {
            List<Resume> remaining = resumeRepository.findByCandidateIdOrderByCreatedAtDescIdDesc(candidate.getId());
            if (!remaining.isEmpty()) {
                Resume next = remaining.get(0);
                next.setActive(true);
                resumeRepository.save(next);
                candidate.setActiveResumeId(next.getId());
            } else {
                candidate.setActiveResumeId(null);
            }
            candidateRepository.save(candidate);
        }
    }

    public Resume getOwnedResumeOrThrow(Long resumeId, Long candidateId) {
        return resumeRepository.findByIdAndCandidateId(resumeId, candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found for this candidate"));
    }

    private void authorizeDownload(Resume resume) {
        UserPrincipal currentUser = SecurityUtils.getCurrentUser();
        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }
        if (currentUser.getRole() == Role.CANDIDATE) {
            if (!resume.getCandidate().getUser().getId().equals(currentUser.getId())) {
                throw new ForbiddenException("You are not authorized to download another candidate's resume");
            }
            return;
        }
        if (currentUser.getRole() == Role.RECRUITER) {
            Recruiter recruiter = recruiterRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ForbiddenException("Recruiter profile not found"));
            if (recruiter.getCompany() == null) {
                throw new ForbiddenException("Recruiter is not associated with any company");
            }
            boolean hasAppliedToCompany = applicationRepository.existsByCandidateIdAndJobCompanyId(
                    resume.getCandidate().getId(),
                    recruiter.getCompany().getId());
            if (!hasAppliedToCompany) {
                throw new ForbiddenException(
                        "Recruiters can only download resumes of candidates who applied to their company");
            }
            return;
        }
        throw new ForbiddenException("Access denied");
    }

    private String extractAndValidateExtension(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return ".pdf";
        }
        if (lower.endsWith(".docx")) {
            return ".docx";
        }
        throw new BadRequestException("Unsupported file format. Only PDF and DOCX resumes are allowed");
    }

    private String validateMimeAndMagicBytes(MultipartFile file, String extension) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Invalid content type. Only PDF and DOCX files are supported");
        }
        if (".pdf".equals(extension) && !PDF_MIME.equals(contentType)) {
            throw new BadRequestException("File extension does not match PDF content type");
        }
        if (".docx".equals(extension) && !DOCX_MIME.equals(contentType)) {
            throw new BadRequestException("File extension does not match DOCX content type");
        }

        try (InputStream is = file.getInputStream()) {
            byte[] header = is.readNBytes(4);
            if (".pdf".equals(extension)) {
                if (header.length < 4 || header[0] != '%' || header[1] != 'P' || header[2] != 'D' || header[3] != 'F') {
                    throw new BadRequestException("Invalid PDF file signature");
                }
            } else {
                // DOCX files are ZIP archives starting with PK\x03\x04
                if (header.length < 2 || header[0] != 'P' || header[1] != 'K') {
                    throw new BadRequestException("Invalid DOCX file signature");
                }
            }
        } catch (IOException ex) {
            throw new FileStorageException("Unable to inspect uploaded resume file", ex);
        }
        return contentType;
    }

    private String sanitizeFilename(String name) {
        String base = name.replace("\\", "/");
        int slashIdx = base.lastIndexOf('/');
        if (slashIdx >= 0) {
            base = base.substring(slashIdx + 1);
        }
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public record ResumeDownload(Resume metadata, Resource resource) {
    }
}
