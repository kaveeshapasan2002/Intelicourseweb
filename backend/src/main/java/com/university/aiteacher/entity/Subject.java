package com.university.aiteacher.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subjects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "degree_programme_id", nullable = false)
    private DegreeProgramme degreeProgramme;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false)
    private int semester;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
