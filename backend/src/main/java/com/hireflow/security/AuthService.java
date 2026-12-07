package com.hireflow.security;

import com.hireflow.candidate.entity.Candidate;
import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.company.entity.Company;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.dto.UserSummaryDto;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.CompanyVerificationStatus;
import com.hireflow.entity.NotificationType;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.ResourceNotFoundException;
import com.hireflow.exception.UnauthorizedException;
import com.hireflow.mapper.UserMapper;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.entity.Recruiter;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.dto.AuthResponse;
import com.hireflow.security.dto.LoginRequest;
import com.hireflow.security.dto.RefreshTokenRequest;
import com.hireflow.security.dto.RegisterRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CandidateRepository candidateRepository;
    private final RecruiterRepository recruiterRepository;
    private final CompanyRepository companyRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${hireflow.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.getRole() == Role.ADMIN) {
            throw new ForbiddenException("Self-registration for ADMIN role is not permitted");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .role(request.getRole())
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        user = userRepository.save(user);

        if (request.getRole() == Role.CANDIDATE) {
            Candidate candidate = Candidate.builder()
                    .user(user)
                    .phone(request.getPhone())
                    .location(request.getLocation())
                    .totalExperienceYears(0)
                    .build();
            candidateRepository.save(candidate);
        } else if (request.getRole() == Role.RECRUITER) {
            Company company = resolveRecruiterCompany(request);
            Recruiter recruiter = Recruiter.builder()
                    .user(user)
                    .company(company)
                    .phone(request.getPhone())
                    .jobTitle(request.getJobTitle() != null ? request.getJobTitle() : "Talent Acquisition Specialist")
                    .isPrimaryContact(company != null && recruiterRepository.countByCompanyId(company.getId()) == 0)
                    .build();
            recruiterRepository.save(recruiter);
        }

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientUserId(user.getId())
                .recipientEmail(user.getEmail())
                .recipientName(user.getFullName())
                .type(NotificationType.REGISTRATION_SUCCESS)
                .title("Welcome to HireFlow")
                .message("Your " + user.getRole().name().toLowerCase(Locale.ROOT) + " account has been created successfully.")
                .referenceType("USER")
                .referenceId(user.getId())
                .sendEmail(true)
                .build());

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword()));

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("Account is not active. Please contact support.");
        }

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired or been revoked");
        }

        User user = stored.getUser();
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("Account is suspended or inactive");
        }

        // Rotate refresh token on each use
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        if (refreshTokenValue != null && !refreshTokenValue.isBlank()) {
            refreshTokenRepository.findByToken(refreshTokenValue).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
            return;
        }
        Long currentUserId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        refreshTokenRepository.revokeAllActiveByUser(user);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUserProfile() {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toSummaryDto(user);
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID() + "-" + UUID.randomUUID())
                .expiresAt(Instant.now().plusMillis(refreshTokenExpirationMs))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresInMs(jwtService.getAccessTokenExpirationMs())
                .user(userMapper.toSummaryDto(user))
                .build();
    }

    private Company resolveRecruiterCompany(RegisterRequest request) {
        if (request.getCompanyId() != null) {
            return companyRepository.findById(request.getCompanyId())
                    .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + request.getCompanyId()));
        }
        if (request.getCompanyName() != null && !request.getCompanyName().isBlank()) {
            String trimmedName = request.getCompanyName().trim();
            return companyRepository.findByNameIgnoreCase(trimmedName)
                    .orElseGet(() -> companyRepository.save(Company.builder()
                            .name(trimmedName)
                            .slug(toUniqueSlug(trimmedName))
                            .verificationStatus(CompanyVerificationStatus.PENDING)
                            .build()));
        }
        return null;
    }

    private String toUniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "company";
        }
        String candidateSlug = base;
        int suffix = 1;
        while (companyRepository.existsBySlug(candidateSlug)) {
            candidateSlug = base + "-" + suffix++;
        }
        return candidateSlug;
    }
}
