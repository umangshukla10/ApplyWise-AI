package com.jobtracker.backend.service;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Deterministic Java Algorithmic Skill Matching Engine.
 * Extracts technical competencies, normalizes synonyms, and calculates
 * transparent keyword overlap between resume text and job descriptions.
 */
@Slf4j
@Service
public class SkillMatchingService {

    @Data
    @Builder
    public static class SkillMatchResult {
        private Set<String> matchedSkills;
        private Set<String> missingSkills;
        private Set<String> resumeSkills;
        private Set<String> jobSkills;
        private int matchPercentage;
    }

    /**
     * Skill definition mapping canonical name to regex pattern matching variations and synonyms.
     */
    private record SkillDefinition(String canonicalName, Pattern pattern) {}

    private final List<SkillDefinition> skillDefinitions;

    public SkillMatchingService() {
        this.skillDefinitions = buildSkillTaxonomy();
    }

    /**
     * Extract normalized technical skills found in the given text.
     */
    public Set<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptySet();
        }

        Set<String> foundSkills = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (SkillDefinition skill : skillDefinitions) {
            if (skill.pattern().matcher(text).find()) {
                foundSkills.add(skill.canonicalName());
            }
        }
        return foundSkills;
    }

    /**
     * Calculate transparent algorithmic skill matching between resume text and job description.
     */
    public SkillMatchResult calculateMatch(String resumeText, String jobDescription) {
        Set<String> resumeSkills = extractSkills(resumeText);
        Set<String> jobSkills = extractSkills(jobDescription);

        // Skills present in both JD and Resume
        Set<String> matchedSkills = jobSkills.stream()
                .filter(resumeSkills::contains)
                .collect(Collectors.toCollection(TreeSet::new));

        // Skills required by JD but missing in Resume
        Set<String> missingSkills = jobSkills.stream()
                .filter(skill -> !resumeSkills.contains(skill))
                .collect(Collectors.toCollection(TreeSet::new));

        int percentage = 0;
        if (!jobSkills.isEmpty()) {
            percentage = (int) Math.round(((double) matchedSkills.size() / jobSkills.size()) * 100.0);
        } else if (!resumeSkills.isEmpty()) {
            // If the JD specifies no detected technical keywords, provide a neutral baseline
            percentage = 50;
        }

        percentage = Math.max(0, Math.min(100, percentage));

        return SkillMatchResult.builder()
                .matchedSkills(matchedSkills)
                .missingSkills(missingSkills)
                .resumeSkills(resumeSkills)
                .jobSkills(jobSkills)
                .matchPercentage(percentage)
                .build();
    }

    /**
     * Builds standard software engineering skill taxonomy and regex patterns.
     */
    private static List<SkillDefinition> buildSkillTaxonomy() {
        List<SkillDefinition> list = new ArrayList<>();

        // Languages
        add(list, "Java", "\\bjava\\b(?!script)");
        add(list, "Python", "\\bpython\\b");
        add(list, "JavaScript", "\\b(javascript|js)\\b");
        add(list, "TypeScript", "\\b(typescript|ts)\\b");
        add(list, "C++", "\\bc\\+\\+\\b");
        add(list, "C#", "\\bc#|\\bcsharp\\b");
        add(list, "Go", "\\b(golang|go)\\b");
        add(list, "Kotlin", "\\bkotlin\\b");
        add(list, "Scala", "\\bscala\\b");
        add(list, "Rust", "\\brust\\b");
        add(list, "SQL", "\\bsql\\b");
        add(list, "HTML5", "\\bhtml5?\\b");
        add(list, "CSS3", "\\bcss3?\\b");
        add(list, "Bash", "\\b(bash|shell scripting)\\b");

        // Backend & Java Ecosystem
        add(list, "Spring Boot", "\\b(spring\\s*boot|springboot)\\b");
        add(list, "Spring Framework", "\\bspring(\\s*framework)?\\b(?!\\s*boot|\\s*security|\\s*cloud)");
        add(list, "Spring Security", "\\b(spring\\s*security|springsecurity)\\b");
        add(list, "Spring Cloud", "\\b(spring\\s*cloud|springcloud)\\b");
        add(list, "Hibernate", "\\bhibernate\\b");
        add(list, "JPA", "\\b(jpa|jakarta\\s*persistence)\\b");
        add(list, "Maven", "\\bmaven\\b");
        add(list, "Gradle", "\\bgradle\\b");
        add(list, "JDBC", "\\bjdbc\\b");

        // Web Frameworks & Frontend
        add(list, "React", "\\breact(\\.js|js)?\\b");
        add(list, "Angular", "\\bangular(\\.js|js)?\\b");
        add(list, "Vue.js", "\\bvue(\\.js|js)?\\b");
        add(list, "Node.js", "\\bnode(\\.js|js)?\\b");
        add(list, "Express.js", "\\bexpress(\\.js|js)?\\b");
        add(list, "Next.js", "\\bnext(\\.js|js)?\\b");
        add(list, "Tailwind CSS", "\\btailwind(\\s*css)?\\b");

        // Databases & Caching
        add(list, "PostgreSQL", "\\b(postgresql|postgres)\\b");
        add(list, "MySQL", "\\bmysql\\b");
        add(list, "MongoDB", "\\bmongodb|\\bmongo\\b");
        add(list, "Redis", "\\bredis\\b");
        add(list, "Elasticsearch", "\\belasticsearch|\\belastic\\b");
        add(list, "Oracle DB", "\\boracle(\\s*database|\\s*db)?\\b");
        add(list, "Cassandra", "\\bcassandra\\b");
        add(list, "DynamoDB", "\\bdynamodb\\b");

        // Messaging & Distributed Systems
        add(list, "Apache Kafka", "\\b(apache\\s*)?kafka\\b");
        add(list, "RabbitMQ", "\\brabbitmq\\b");
        add(list, "Microservices", "\\bmicro-?services?\\b");
        add(list, "REST APIs", "\\b(rest\\s*apis?|restful|rest)\\b");
        add(list, "GraphQL", "\\bgraphql\\b");
        add(list, "gRPC", "\\bgrpc\\b");
        add(list, "Event-Driven Architecture", "\\bevent-?driven(\\s*architecture)?\\b");

        // Cloud & DevOps
        add(list, "AWS", "\\b(aws|amazon\\s*web\\s*services)\\b");
        add(list, "Docker", "\\bdocker\\b");
        add(list, "Kubernetes", "\\b(kubernetes|k8s)\\b");
        add(list, "Google Cloud (GCP)", "\\b(gcp|google\\s*cloud(\\s*platform)?)\\b");
        add(list, "Microsoft Azure", "\\b(azure|microsoft\\s*azure)\\b");
        add(list, "CI/CD", "\\b(ci/?cd|continuous\\s*integration)\\b");
        add(list, "Jenkins", "\\bjenkins\\b");
        add(list, "GitHub Actions", "\\bgithub\\s*actions\\b");
        add(list, "Terraform", "\\bterraform\\b");
        add(list, "Linux", "\\blinux|\\bunix\\b");

        // Architecture & Practices
        add(list, "Multithreading", "\\b(multithreading|concurrency|thread\\s*pool)\\b");
        add(list, "Design Patterns", "\\bdesign\\s*patterns?\\b");
        add(list, "Clean Architecture", "\\bclean\\s*architecture\\b");
        add(list, "TDD", "\\b(tdd|test-?driven\\s*development)\\b");
        add(list, "JUnit", "\\bjunit(5|4)?\\b");
        add(list, "Mockito", "\\bmockito\\b");
        add(list, "Git", "\\bgit\\b(?!hub|lab)");
        add(list, "Agile", "\\b(agile|scrum|kanban)\\b");

        return Collections.unmodifiableList(list);
    }

    private static void add(List<SkillDefinition> list, String name, String regex) {
        list.add(new SkillDefinition(name, Pattern.compile(regex, Pattern.CASE_INSENSITIVE)));
    }
}
