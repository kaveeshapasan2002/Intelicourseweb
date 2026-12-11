package com.university.aiteacher.config;

import com.university.aiteacher.entity.*;
import com.university.aiteacher.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class DevDataSeeder implements CommandLineRunner {

    private final FacultyRepository facultyRepository;
    private final DegreeProgrammeRepository programmeRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final LectureRepository lectureRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (facultyRepository.count() > 0) {
            return;
        }
        log.info("Seeding initial university faculties, programmes, subjects, lectures, and demo accounts...");

        Faculty computing = facultyRepository.save(Faculty.builder()
                .code("FOC")
                .name("Faculty of Computing")
                .build());

        Faculty engineering = facultyRepository.save(Faculty.builder()
                .code("FOE")
                .name("Faculty of Engineering")
                .build());

        DegreeProgramme bscCs = programmeRepository.save(DegreeProgramme.builder()
                .faculty(computing)
                .code("BSC-CS")
                .name("BSc (Hons) in Computer Science")
                .build());

        programmeRepository.save(DegreeProgramme.builder()
                .faculty(computing)
                .code("BSC-SE")
                .name("BSc (Hons) in Software Engineering")
                .build());

        programmeRepository.save(DegreeProgramme.builder()
                .faculty(engineering)
                .code("BENG-EE")
                .name("BEng in Electrical & Electronic Engineering")
                .build());

        Subject dsa = subjectRepository.save(Subject.builder()
                .degreeProgramme(bscCs)
                .code("CS201")
                .name("Data Structures and Algorithms")
                .semester(3)
                .academicYear("2025/2026")
                .description("Fundamental data structures, algorithm analysis, recursion, trees, graphs, and sorting.")
                .build());

        Subject os = subjectRepository.save(Subject.builder()
                .degreeProgramme(bscCs)
                .code("CS305")
                .name("Operating Systems")
                .semester(5)
                .academicYear("2025/2026")
                .description("Process management, CPU scheduling, concurrency, deadlocks, memory management, and file systems.")
                .build());

        Subject dbms = subjectRepository.save(Subject.builder()
                .degreeProgramme(bscCs)
                .code("CS204")
                .name("Database Management Systems")
                .semester(4)
                .academicYear("2025/2026")
                .description("Relational modeling, SQL, normalization, indexing, query optimization, and ACID transactions.")
                .build());

        lectureRepository.save(Lecture.builder()
                .subject(dsa).lectureNumber(1)
                .title("Asymptotic Analysis & Big-O Notation")
                .description("Time and space complexity analysis, worst/average/best cases, recurrence relations.")
                .build());
        lectureRepository.save(Lecture.builder()
                .subject(dsa).lectureNumber(2)
                .title("Trees, Binary Search Trees & Balanced Trees")
                .description("Tree traversals, BST operations, AVL rotations, and balanced tree invariants.")
                .build());
        lectureRepository.save(Lecture.builder()
                .subject(dsa).lectureNumber(3)
                .title("Graph Algorithms & Shortest Paths")
                .description("BFS, DFS, topological sort, Dijkstra's algorithm, and minimum spanning trees.")
                .build());

        lectureRepository.save(Lecture.builder()
                .subject(os).lectureNumber(1)
                .title("Processes, Threads & CPU Scheduling")
                .description("Process states, context switching, FCFS, SJF, Round Robin, and multilevel queues.")
                .build());
        lectureRepository.save(Lecture.builder()
                .subject(os).lectureNumber(2)
                .title("Synchronization & Deadlocks")
                .description("Critical section problem, mutexes, semaphores, Banker's algorithm, and deadlock handling.")
                .build());

        lectureRepository.save(Lecture.builder()
                .subject(dbms).lectureNumber(1)
                .title("Normalization & Functional Dependencies")
                .description("1NF, 2NF, 3NF, BCNF decomposition and lossless join properties.")
                .build());

        userRepository.save(User.builder()
                .email("admin@university.edu")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .fullName("Dr. Elena Vance (Admin)")
                .role(Role.ADMIN)
                .knowledgeLevel(KnowledgeLevel.ADVANCED)
                .build());

        userRepository.save(User.builder()
                .email("lecturer@university.edu")
                .passwordHash(passwordEncoder.encode("Lecturer@123"))
                .fullName("Prof. Alan Grant")
                .role(Role.LECTURER)
                .degreeProgramme(bscCs)
                .knowledgeLevel(KnowledgeLevel.ADVANCED)
                .build());

        User student = userRepository.save(User.builder()
                .email("student@university.edu")
                .passwordHash(passwordEncoder.encode("Student@123"))
                .fullName("Alex Perera")
                .role(Role.STUDENT)
                .degreeProgramme(bscCs)
                .knowledgeLevel(KnowledgeLevel.INTERMEDIATE)
                .build());

        enrollmentRepository.save(Enrollment.builder().student(student).subject(dsa).build());
        enrollmentRepository.save(Enrollment.builder().student(student).subject(os).build());
        enrollmentRepository.save(Enrollment.builder().student(student).subject(dbms).build());

        log.info("Demo seed complete. Accounts: admin@university.edu / Admin@123, lecturer@university.edu / Lecturer@123, student@university.edu / Student@123");
    }
}
