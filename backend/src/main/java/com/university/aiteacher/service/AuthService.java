package com.university.aiteacher.service;

import com.university.aiteacher.dto.AuthDtos.*;
import com.university.aiteacher.entity.DegreeProgramme;
import com.university.aiteacher.entity.KnowledgeLevel;
import com.university.aiteacher.entity.Role;
import com.university.aiteacher.entity.User;
import com.university.aiteacher.exception.DuplicateResourceException;
import com.university.aiteacher.exception.ResourceNotFoundException;
import com.university.aiteacher.repository.DegreeProgrammeRepository;
import com.university.aiteacher.repository.UserRepository;
import com.university.aiteacher.security.CustomUserDetails;
import com.university.aiteacher.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final DegreeProgrammeRepository programmeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        DegreeProgramme programme = null;
        if (req.degreeProgrammeId() != null) {
            programme = programmeRepository.findById(req.degreeProgrammeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Degree programme not found"));
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .role(Role.STUDENT)
                .degreeProgramme(programme)
                .knowledgeLevel(req.knowledgeLevel() != null ? req.knowledgeLevel() : KnowledgeLevel.INTERMEDIATE)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        CustomUserDetails principal = new CustomUserDetails(saved);
        String token = jwtTokenProvider.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtTokenProvider.getExpirationMs(), toProfile(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, req.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        CustomUserDetails principal = new CustomUserDetails(user);
        String token = jwtTokenProvider.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtTokenProvider.getExpirationMs(), toProfile(user));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(req.fullName().trim());
        if (req.knowledgeLevel() != null) {
            user.setKnowledgeLevel(req.knowledgeLevel());
        }
        if (req.degreeProgrammeId() != null) {
            DegreeProgramme programme = programmeRepository.findById(req.degreeProgrammeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Degree programme not found"));
            user.setDegreeProgramme(programme);
        }
        return toProfile(userRepository.save(user));
    }

    public UserProfileResponse toProfile(User user) {
        DegreeProgramme dp = user.getDegreeProgramme();
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                dp != null ? dp.getId() : null,
                dp != null ? dp.getName() : null,
                user.getKnowledgeLevel(),
                user.getCreatedAt()
        );
    }
}
