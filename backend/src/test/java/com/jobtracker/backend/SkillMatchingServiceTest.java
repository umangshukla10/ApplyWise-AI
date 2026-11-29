package com.jobtracker.backend;

import com.jobtracker.backend.service.SkillMatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillMatchingServiceTest {

    private SkillMatchingService skillMatchingService;

    @BeforeEach
    void setUp() {
        skillMatchingService = new SkillMatchingService();
    }

    @Test
    @DisplayName("Should accurately extract technical skills from text")
    void testExtractSkillsFromText() {
        String text = """
                Senior Java Developer needed with hands-on experience in Spring Boot,
                PostgreSQL, Docker, and REST APIs. Microservices architecture experience is a plus.
                """;

        Set<String> skills = skillMatchingService.extractSkills(text);

        assertTrue(skills.contains("Java"));
        assertTrue(skills.contains("Spring Boot"));
        assertTrue(skills.contains("PostgreSQL"));
        assertTrue(skills.contains("Docker"));
        assertTrue(skills.contains("REST APIs"));
        assertTrue(skills.contains("Microservices"));
        assertFalse(skills.contains("JavaScript")); // Word boundary check ensures Java != JavaScript
    }

    @Test
    @DisplayName("Should normalize common skill synonyms and acronyms")
    void testSynonymNormalization() {
        String text = "Looking for an engineer proficient with k8s, postgres, and springboot.";
        Set<String> skills = skillMatchingService.extractSkills(text);

        assertTrue(skills.contains("Kubernetes"), "k8s should normalize to Kubernetes");
        assertTrue(skills.contains("PostgreSQL"), "postgres should normalize to PostgreSQL");
        assertTrue(skills.contains("Spring Boot"), "springboot should normalize to Spring Boot");
    }

    @Test
    @DisplayName("Should calculate transparent overlap, missing skills, and match percentage")
    void testCalculateMatch() {
        String resume = """
                Software Engineer with 4 years building Java backend systems using
                Spring Boot, PostgreSQL, Docker, Maven, Git, and JUnit.
                """;

        String jobDescription = """
                We are hiring a Backend Engineer.
                Required: Java, Spring Boot, PostgreSQL, Docker, Kubernetes, AWS, Apache Kafka.
                """;

        SkillMatchingService.SkillMatchResult result = skillMatchingService.calculateMatch(resume, jobDescription);

        assertNotNull(result);
        // Matched: Java, Spring Boot, PostgreSQL, Docker (4 skills)
        assertTrue(result.getMatchedSkills().contains("Java"));
        assertTrue(result.getMatchedSkills().contains("Spring Boot"));
        assertTrue(result.getMatchedSkills().contains("PostgreSQL"));
        assertTrue(result.getMatchedSkills().contains("Docker"));

        // Missing: Kubernetes, AWS, Apache Kafka (3 skills)
        assertTrue(result.getMissingSkills().contains("Kubernetes"));
        assertTrue(result.getMissingSkills().contains("AWS"));
        assertTrue(result.getMissingSkills().contains("Apache Kafka"));

        // Total required = 7. 4/7 = 57%
        assertEquals(57, result.getMatchPercentage());
    }

    @Test
    @DisplayName("Should return 100% match when all required skills exist in resume")
    void testCalculateMatchPerfectOverlap() {
        String resume = "Proficient in Java, Spring Boot, and PostgreSQL.";
        String jobDescription = "Looking for a developer with Java, Spring Boot, and PostgreSQL.";

        SkillMatchingService.SkillMatchResult result = skillMatchingService.calculateMatch(resume, jobDescription);
        assertEquals(100, result.getMatchPercentage());
        assertTrue(result.getMissingSkills().isEmpty());
    }

    @Test
    @DisplayName("Should handle empty or blank inputs gracefully")
    void testEmptyInputs() {
        SkillMatchingService.SkillMatchResult result = skillMatchingService.calculateMatch("", "");
        assertEquals(0, result.getMatchPercentage());
        assertTrue(result.getMatchedSkills().isEmpty());
        assertTrue(result.getMissingSkills().isEmpty());
    }
}
