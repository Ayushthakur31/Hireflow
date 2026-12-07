package com.hireflow.security;

import com.hireflow.candidate.repository.CandidateRepository;
import com.hireflow.company.repository.CompanyRepository;
import com.hireflow.dto.UserSummaryDto;
import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.exception.DuplicateResourceException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.UnauthorizedException;
import com.hireflow.mapper.UserMapper;
import com.hireflow.notification.event.NotificationEvent;
import com.hireflow.recruiter.repository.RecruiterRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.dto.AuthResponse;
import com.hireflow.security.dto.LoginRequest;
import com.hireflow.security.dto.RefreshTokenRequest;
import com.hireflow.security.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CandidateRepository candidateRepository;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private CompanyRepository companyRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserMapper userMapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTokenExpirationMs", 604800000L);
    }

    @Test
    void registerCandidate_success_createsUserCandidateAndTokens() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Aarav Sharma");
        req.setEmail("Aarav@Example.com");
        req.setPassword("StrongPass@123");
        req.setRole(Role.CANDIDATE);
        req.setLocation("Bengaluru");

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass@123")).thenReturn("$2a$12$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(jwtService.generateAccessToken(any())).thenReturn("jwt-access-token");
        when(jwtService.getAccessTokenExpirationMs()).thenReturn(900000L);
        when(userMapper.toSummaryDto(any(User.class))).thenReturn(
                UserSummaryDto.builder().id(10L).email("aarav@example.com").role(Role.CANDIDATE).build());

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt-access-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        verify(candidateRepository).save(any());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
        verify(eventPublisher).publishEvent(any(NotificationEvent.class));
    }

    @Test
    void registerAdmin_forbidden() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Hacker");
        req.setEmail("admin@example.com");
        req.setPassword("StrongPass@123");
        req.setRole(Role.ADMIN);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ADMIN");
        verifyNoInteractions(userRepository);
    }

    @Test
    void registerDuplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Aarav");
        req.setEmail("dup@example.com");
        req.setPassword("StrongPass@123");
        req.setRole(Role.CANDIDATE);

        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(DuplicateResourceException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginSuspendedAccount_throwsForbidden() {
        LoginRequest req = new LoginRequest();
        req.setEmail("suspended@example.com");
        req.setPassword("Pass@1234");

        User suspended = User.builder()
                .id(5L)
                .email("suspended@example.com")
                .passwordHash("hash")
                .fullName("Suspended")
                .role(Role.CANDIDATE)
                .accountStatus(AccountStatus.SUSPENDED)
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(null);
        when(userRepository.findByEmailIgnoreCase("suspended@example.com")).thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void refreshExpiredToken_throwsUnauthorized() {
        RefreshTokenRequest req = new RefreshTokenRequest();
        req.setRefreshToken("expired-tok");

        RefreshToken expired = RefreshToken.builder()
                .id(1L)
                .token("expired-tok")
                .expiresAt(Instant.now().minusSeconds(60))
                .revoked(false)
                .build();
        when(refreshTokenRepository.findByToken("expired-tok")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.refresh(req))
                .isInstanceOf(UnauthorizedException.class);
    }
}
