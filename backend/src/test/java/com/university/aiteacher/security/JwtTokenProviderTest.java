package com.university.aiteacher.security;

import com.university.aiteacher.entity.KnowledgeLevel;
import com.university.aiteacher.entity.Role;
import com.university.aiteacher.entity.User;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    @Test
    void shouldGenerateAndValidateJwtToken() {
        JwtTokenProvider provider = new JwtTokenProvider("test-super-secret-key-for-unit-tests-2026", 3600000L);
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .email("alex@university.edu")
                .passwordHash("hashed")
                .fullName("Alex Perera")
                .role(Role.STUDENT)
                .knowledgeLevel(KnowledgeLevel.INTERMEDIATE)
                .active(true)
                .build();

        String token = provider.generateToken(new CustomUserDetails(user));

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmailFromToken(token)).isEqualTo("alex@university.edu");
        assertThat(provider.getUserIdFromToken(token)).isEqualTo(userId);
    }

    @Test
    void shouldRejectTamperedOrMalformedToken() {
        JwtTokenProvider provider = new JwtTokenProvider("test-super-secret-key-for-unit-tests-2026", 3600000L);
        assertThat(provider.validateToken("not.a.valid.jwt")).isFalse();
    }
}
