package com.Anitha.ATS.service;

import com.Anitha.ATS.entity.JobRole;
import com.Anitha.ATS.entity.Resume;
import com.Anitha.ATS.repository.ResumeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DataLoader implements CommandLineRunner {

    @Autowired
    private ResumeService resumeService;

    @Autowired
    private ResumeRepository resumeRepository;

    @Override
    public void run(String... args) throws Exception {

        // ✅ Resume 1
        Resume r1 = new Resume();
        r1.setName("Anita Sharma");
        r1.setEmail("anita.sharma@example.com");
        r1.setPhone("9876543210");
        r1.setEducation("B.Tech Computer Science");
        r1.setExperience("2 years in backend development");
        r1.setSkills(Set.of("Java", "REST API", "Docker", "Spring Boot", "AWS"));
        r1.setResumeText("I have 2 years of experience as a Java Developer. Skilled in Spring Boot, REST API development, Docker containerization, and AWS deployment.");
        r1.setJobRole(new JobRole(1L));

        // ✅ Resume 2
        Resume r2 = new Resume();
        r2.setName("Rohit Verma");
        r2.setEmail("rohit.verma@example.com");
        r2.setPhone("9123456780");
        r2.setEducation("B.E. Information Technology");
        r2.setExperience("3 years in web development");
        r2.setSkills(Set.of("Java", "CSS", "Git", "Docker", "JavaScript", "MySQL", "Spring Boot", "HTML", "React"));
        r2.setResumeText("Experienced Full Stack Developer with 3 years of experience. Skilled in Java backend, React frontend, MySQL databases, Git version control, and Docker deployment.");
        r2.setJobRole(new JobRole(2L));

        // ✅ Process resumes: either save new or update existing
        processResume(r1);
        processResume(r2);
    }

    private void processResume(Resume resume) {
        resumeRepository.findByEmail(resume.getEmail())
                .map(existingResume -> {
                    // Update existing resume: recalculate scores and feedback
                    existingResume.setName(resume.getName());
                    existingResume.setPhone(resume.getPhone());
                    existingResume.setEducation(resume.getEducation());
                    existingResume.setExperience(resume.getExperience());
                    existingResume.setSkills(resume.getSkills());
                    existingResume.setResumeText(resume.getResumeText());
                    existingResume.setJobRole(resume.getJobRole());
                    return resumeService.saveResume(existingResume);
                })
                .orElseGet(() -> {
                    // Save new resume
                    return resumeService.saveResume(resume);
                });
    }
}