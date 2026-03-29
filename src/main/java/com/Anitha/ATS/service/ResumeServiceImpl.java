package com.Anitha.ATS.service;

import com.Anitha.ATS.entity.JobRole;
import com.Anitha.ATS.entity.Resume;
import com.Anitha.ATS.repository.JobRoleRepository;
import com.Anitha.ATS.repository.ResumeRepository;
import jakarta.transaction.Transactional;
import opennlp.tools.postag.POSTaggerME;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ResumeServiceImpl implements ResumeService {
    private final POSTaggerME posTagger;
    private JobRoleRepository jobRoleRepository;
    private final ResumeRepository resumeRepository;
    private static final Set<String> STOPWORDS = Set.of(
            "and","or","the","a","an","to","for","of","in","on",
            "with","by","is","are","was","were","be","been",
            "this","that","these","those","using","required",
            "responsibilities","experience","work","role"
    );
    private static final Set<String> VALID_SKILLS = Set.of(
            "java","spring","spring boot","spring mvc",
            "react","react.js","angular","vue",
            "html","css","javascript","typescript",
            "node","express",
            "docker","aws","kubernetes",
            "mysql","postgresql","mongodb",
            "rest","api","rest api","microservices",
            "git","github","jira",
            "hibernate","jpa",
            "postgres sql",
            "java script",
            "c","c++","python","sql"
    );


    public ResumeServiceImpl(ResumeRepository resumeRepository,
                             JobRoleRepository jobRoleRepository,
                             POSTaggerME posTagger) {

        this.resumeRepository = resumeRepository;
        this.jobRoleRepository = jobRoleRepository;
        this.posTagger = posTagger;
    }
    @Override
    @Transactional
    public Resume saveResume(Resume resume) {

        // 1️⃣ Fetch full JobRole from DB
        if (resume.getJobRole() != null && resume.getJobRole().getId() != null) {
            JobRole fullJobRole = jobRoleRepository.findById(resume.getJobRole().getId())
                    .orElseThrow(() -> new RuntimeException("JobRole not found"));
            resume.setJobRole(fullJobRole);
        }

        // 2️⃣ Prepare resume skills
        Set<String> resumeSkills = new HashSet<>();
        if (resume.getSkills() != null && !resume.getSkills().isEmpty()) {
            resumeSkills = resume.getSkills()
                    .stream()
                    .map(String::trim)
                    .collect(Collectors.toSet());
        }

        // 3️⃣ Prepare job skills
        Set<String> jobSkills = new HashSet<>();
        if (resume.getJobRole() != null && resume.getJobRole().getRequiredSkills() != null) {
            jobSkills = resume.getJobRole().getRequiredSkills();
        }

        // 4️⃣ Exact Skill Matching + Feedback
        int matches = 0;
        List<String> feedback = new ArrayList<>();
        for (String skill : jobSkills) {
            boolean found = resumeSkills.stream()
                    .anyMatch(rs -> rs.equalsIgnoreCase(skill));

            if (found) matches++;
            else feedback.add("Add " + skill);
        }

        double exactScore = 0;
        if (!jobSkills.isEmpty()) {
            exactScore = (matches / (double) jobSkills.size()) * 100;
        }

        // 5️⃣ Semantic Matching (Cosine Similarity)
        // New TF-IDF + Cosine similarity
        String jobText = String.join(" ", jobSkills);
        String resumeText = resume.getResumeText() != null ? resume.getResumeText() : "";
        double semanticScore = calculateTfIdfCosineSimilarity(jobText, resumeText) * 100;
        // 6️⃣ Final Weighted Score
        double finalScore = (exactScore * 0.4) + (semanticScore * 0.6);
        double roundedScore = Math.round(finalScore * 100.0) / 100.0;

        resume.setExactScore(Math.round(exactScore * 100.0) / 100.0);
        resume.setSemanticScore(Math.round(semanticScore * 100.0) / 100.0);
        resume.setAtsScore(roundedScore);

        if (roundedScore >= 85) resume.setMatchLevel("Strong Match");
        else if (roundedScore >= 60) resume.setMatchLevel("Moderate Match");
        else resume.setMatchLevel("Low Match");

        resume.setFeedback(feedback);

        // 7️⃣ Save Resume
        return resumeRepository.save(resume);
    }
    @Override
    public Map<String, Object> processResumeFile(MultipartFile file, Long jobRoleId) throws Exception {

        // 1️⃣ Extract raw text
        String resumeText;

        if ("application/pdf".equals(file.getContentType())) {
            resumeText = extractTextFromPDF(file);
        } else if ("text/plain".equals(file.getContentType())) {
            resumeText = new String(file.getBytes(), StandardCharsets.UTF_8);
        } else {
            throw new RuntimeException("Unsupported file type");
        }

        // 2️⃣ Clean text
        String cleanedText = resumeText
                .replace("\0", "")
                .replaceAll("[^a-zA-Z0-9+.#@ ]", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase()
                .trim();

        // 3️⃣ Extract Personal Info
        String name = extractName(resumeText);
        String email = extractEmail(resumeText);
        String phone = extractPhone(resumeText);

        // 🔴 Check duplicate resume
        Optional<Resume> existingResume = resumeRepository.findByEmail(email);

        if (existingResume.isPresent()) {

            Resume oldResume = existingResume.get();

            Map<String, Object> response = new HashMap<>();
            response.put("name", oldResume.getName());
            response.put("email", oldResume.getEmail());
            response.put("phone", oldResume.getPhone());
            response.put("atsScore", oldResume.getAtsScore());
            response.put("exactScore", oldResume.getExactScore());
            response.put("semanticScore", oldResume.getSemanticScore());
            response.put("matchLevel", oldResume.getMatchLevel());
            response.put("feedback", oldResume.getFeedback());

            return response;
        }

        // 4️⃣ Fetch JobRole
        JobRole jobRole = jobRoleRepository.findById(jobRoleId)
                .orElseThrow(() -> new RuntimeException("JobRole not found"));

        // 5️⃣ Extract Education & Experience (USED INTERNALLY ONLY)
        String education = extractEducation(resumeText);
        String experience = extractExperience(resumeText);

        // 6️⃣ Skill Extraction
        Set<String> jobSkills = jobRole.getRequiredSkills();
        Set<String> extractedSkills = new HashSet<>();

        for (String skill : jobSkills) {

            String normalizedSkill = skill.toLowerCase();
            String compactSkill = normalizedSkill.replace(" ", "");

            if (cleanedText.contains(normalizedSkill) ||
                    cleanedText.contains(compactSkill)) {

                extractedSkills.add(skill);
            }
        }

        // 7️⃣ Build Important Text (Internal Processing Only)
        String importantText = (education + " " + experience + " "
                + String.join(" ", extractedSkills))
                .replaceAll("[^a-zA-Z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase();

        // 8️⃣ Create Resume Object
        Resume resume = new Resume();
        resume.setResumeText(importantText);   // stored internally
        resume.setName(name);
        resume.setEmail(email);
        resume.setPhone(phone);
        resume.setEducation(education);        // stored in DB only
        resume.setExperience(experience);      // stored in DB only
        resume.setJobRole(jobRole);
        resume.setSkills(extractedSkills);

        // 9️⃣ Save & Calculate Score
        Resume savedResume = saveResume(resume);

        // 🔟 Return ONLY ATS Result (Clean API Response)
        Map<String, Object> response = new HashMap<>();
        response.put("name", savedResume.getName());
        response.put("email", savedResume.getEmail());
        response.put("phone", savedResume.getPhone());
        response.put("atsScore", savedResume.getAtsScore());
        response.put("exactScore", savedResume.getExactScore());
        response.put("semanticScore", savedResume.getSemanticScore());
        response.put("matchLevel", savedResume.getMatchLevel());
        response.put("feedback", savedResume.getFeedback());

        return response;
    }
    @Override
    public Map<String, Object> processDynamicAnalysis(
            MultipartFile resumeFile,
            MultipartFile jdFile) throws Exception {

        // 1. Extract text
        String resumeText = extractFileText(resumeFile);

        if (jdFile == null || jdFile.isEmpty()) {
            throw new RuntimeException("Job Description PDF is required");
        }

        String jdText = extractFileText(jdFile);

        // 2. Clean text
        String cleanedResume = cleanText(resumeText);
        String cleanedJD = cleanText(jdText);

        // 3. Extract personal info
        String name = extractName(resumeText);
        String email = extractEmail(resumeText);
        String phone = extractPhone(resumeText);

        // 4. Extract JD skills dynamically
        Set<String> jdSkills = extractSkillsFromJD(cleanedJD);

        // 5. Extract matched resume skills
        Set<String> resumeSkills = extractSkillsFromResume(cleanedResume, jdSkills);

        Set<String> matchedSkills = new HashSet<>(resumeSkills);
        Set<String> missingSkills = new HashSet<>(jdSkills);
        missingSkills.removeAll(resumeSkills);

        // 6. Calculate scores
        double exactScore = calculateExactMatch(resumeSkills, jdSkills);
        double semanticScore = calculateTfIdfCosineSimilarity(cleanedResume, cleanedJD) * 100;

        double finalScore = (exactScore * 0.4) + (semanticScore * 0.6);
        double roundedScore = Math.round(finalScore * 100.0) / 100.0;

        String matchLevel;
        if (roundedScore >= 85) matchLevel = "Strong Match";
        else if (roundedScore >= 60) matchLevel = "Moderate Match";
        else matchLevel = "Low Match";

        // 7. Generate feedback
        List<String> feedback = generateFeedback(jdSkills, resumeSkills);

        // 8. Save or overwrite resume in DB
        Resume resume = resumeRepository.findByEmail(email).orElse(new Resume());

        resume.setName(name);
        resume.setEmail(email);
        resume.setPhone(phone);
        resume.setResumeText(cleanedResume);
        resume.setExactScore(Math.round(exactScore * 100.0) / 100.0);
        resume.setSemanticScore(Math.round(semanticScore * 100.0) / 100.0);
        resume.setAtsScore(roundedScore);
        resume.setMatchLevel(matchLevel);
        resume.setSkills(resumeSkills);
        resume.setFeedback(feedback);
        resume.setEducation("Extracted from dynamic analysis");
        resume.setExperience("Dynamic JD based analysis");

        resumeRepository.save(resume); // overwrite existing or save new

        // 9. Prepare response
        Map<String, Object> response = new HashMap<>();
        response.put("name", name);
        response.put("email", email);
        response.put("phone", phone);
        response.put("atsScore", roundedScore);
        response.put("exactScore", Math.round(exactScore * 100.0) / 100.0);
        response.put("semanticScore", Math.round(semanticScore * 100.0) / 100.0);
        response.put("matchLevel", matchLevel);
        response.put("feedback", feedback);
        response.put("matchedSkills", matchedSkills);
        response.put("missingSkills", missingSkills);

        response.put("message", "Resume analyzed and saved successfully.");

        return response;
    }
    private double calculateTfIdfCosineSimilarity(String text1, String text2) {
        // Split and clean text
        List<String> words1 = Arrays.stream(text1.toLowerCase().replaceAll("[^a-zA-Z ]", "").split("\\s+"))
                .filter(w -> !w.isBlank())
                .toList();

        List<String> words2 = Arrays.stream(text2.toLowerCase().replaceAll("[^a-zA-Z ]", "").split("\\s+"))
                .filter(w -> !w.isBlank())
                .toList();

        // Combine unique words
        Set<String> vocabulary = new HashSet<>();
        vocabulary.addAll(words1);
        vocabulary.addAll(words2);

        // Calculate term frequencies
        Map<String, Double> tf1 = calculateTermFrequency(words1, vocabulary);
        Map<String, Double> tf2 = calculateTermFrequency(words2, vocabulary);

        // Calculate IDF
        Map<String, Double> idf = calculateInverseDocumentFrequency(words1, words2, vocabulary);

        // Calculate TF-IDF vectors
        double[] vector1 = new double[vocabulary.size()];
        double[] vector2 = new double[vocabulary.size()];

        int i = 0;
        for (String word : vocabulary) {
            vector1[i] = tf1.get(word) * idf.get(word);
            vector2[i] = tf2.get(word) * idf.get(word);
            i++;
        }

        // Cosine similarity
        double dotProduct = 0.0, norm1 = 0.0, norm2 = 0.0;
        for (i = 0; i < vector1.length; i++) {
            dotProduct += vector1[i] * vector2[i];
            norm1 += Math.pow(vector1[i], 2);
            norm2 += Math.pow(vector2[i], 2);
        }

        if (norm1 == 0 || norm2 == 0) return 0.0;

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private Map<String, Double> calculateTermFrequency(List<String> words, Set<String> vocabulary) {
        Map<String, Double> tf = new HashMap<>();
        for (String word : vocabulary) {
            long count = words.stream().filter(w -> w.equals(word)).count();
            tf.put(word, count / (double) words.size());
        }
        return tf;
    }

    private Map<String, Double> calculateInverseDocumentFrequency(List<String> words1, List<String> words2, Set<String> vocabulary) {
        Map<String, Double> idf = new HashMap<>();
        int totalDocs = 2;
        for (String word : vocabulary) {
            int count = 0;
            if (words1.contains(word)) count++;
            if (words2.contains(word)) count++;
            idf.put(word, Math.log((double) totalDocs / (count + 1)) + 1); // +1 smoothing
        }
        return idf;
    }

    private String extractTextFromPDF(MultipartFile file) throws IOException {
        PDDocument document = PDDocument.load(file.getInputStream());
        PDFTextStripper stripper = new PDFTextStripper();
        String text = stripper.getText(document);
        document.close();
        return text;
    }

    @Override
    public List<Resume> getAllResumes() {
        return resumeRepository.findAll();
    }

    @Override
    public Resume getResumeById(Long id) {
        return resumeRepository.findById(id).orElse(null);
    }

    @Override
    public List<Resume> getRankedResumes(Long jobRoleId) {
        return resumeRepository.findByJobRoleIdOrderByAtsScoreDesc(jobRoleId);
    }

    private String extractPhone(String text) {

        // Step 1: Normalize text (remove unwanted characters but keep + and digits)
        String cleanedText = text
                .replaceAll("[^0-9+]", " ")   // keep digits and +
                .replaceAll("\\s+", " ");     // normalize spaces

        // Step 2: Regex to match different formats
        Pattern pattern = Pattern.compile(
                "(\\+\\d{1,3}\\s?)?\\d{10}"   // +91 9876543210 OR 9876543210
        );

        Matcher matcher = pattern.matcher(cleanedText);

        if (matcher.find()) {
            String phone = matcher.group();

            // Step 3: Clean final number (remove spaces)
            phone = phone.replaceAll("\\s+", "");

            // Step 4: Normalize Indian numbers (remove +91 if present)
            if (phone.startsWith("+91")) {
                phone = phone.substring(3);
            }

            return phone;
        }

        return "Not Found";
    }
    private String extractEmail(String text) {

        // Step 1: Merge broken emails across lines
        String fixedText = text
                .replaceAll("\\r?\\n", " ")     // remove line breaks
                .replaceAll("\\s*@\\s*", "@")   // fix spaces around @
                .replaceAll("\\s*\\.\\s*", ".") // fix spaces around dot
                .replaceAll("\\s+", " ");       // normalize spaces

        // Step 2: Email regex
        Pattern pattern = Pattern.compile(
                "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"
        );

        Matcher matcher = pattern.matcher(fixedText);

        if (matcher.find()) {
            return matcher.group();
        }

        return "Not Found";
    }
    private String extractName(String text) {

        String[] lines = text.split("\\r?\\n");

        // Check only top lines (name is usually at the top)
        for (int i = 0; i < Math.min(6, lines.length); i++) {

            String cleaned = lines[i].trim();

            // Skip empty or very short lines
            if (cleaned.length() < 3) continue;

            // Skip lines containing email or numbers
            if (cleaned.contains("@") || cleaned.matches(".*\\d.*")) continue;

            // Convert to lowercase for filtering
            String lower = cleaned.toLowerCase();

            // Skip common resume headings
            if (lower.contains("resume") ||
                    lower.contains("curriculum") ||
                    lower.contains("vitae") ||
                    lower.contains("profile") ||
                    lower.contains("skills") ||
                    lower.contains("education") ||
                    lower.contains("experience") ||
                    lower.contains("objective") ||
                    lower.contains("summary")) {
                continue;
            }

            // Check word count (name usually 2–4 words)
            String[] words = cleaned.split("\\s+");

            if (words.length >= 2 && words.length <= 4) {
                return cleaned;
            }
        }

        return "Not Found";
    }
    private String extractEducation(String text) {

        String lowerText = text.toLowerCase();

        String[] educationKeywords = {
                "education",
                "academic background",
                "qualification",
                "academic qualifications"
        };

        String[] stopKeywords = {
                "experience",
                "skills",
                "projects",
                "certifications",
                "internships"
        };

        for (String keyword : educationKeywords) {

            int startIndex = lowerText.indexOf(keyword);

            if (startIndex != -1) {

                int endIndex = lowerText.length();

                for (String stop : stopKeywords) {

                    int stopIndex = lowerText.indexOf(stop, startIndex + keyword.length());

                    if (stopIndex != -1 && stopIndex < endIndex) {
                        endIndex = stopIndex;
                    }
                }

                return text.substring(startIndex, endIndex).trim();
            }
        }

        return "Education Section Not Found";
    }
    private String extractExperience(String text) {

        String lowerText = text.toLowerCase();

        String[] experienceKeywords = {
                "experience",
                "work experience",
                "professional experience",
                "employment history"
        };

        String[] stopKeywords = {
                "education",
                "skills",
                "projects",
                "certifications",
                "achievements"
        };

        for (String keyword : experienceKeywords) {

            int startIndex = lowerText.indexOf(keyword);

            if (startIndex != -1) {

                int endIndex = lowerText.length();

                for (String stop : stopKeywords) {

                    int stopIndex = lowerText.indexOf(stop, startIndex + keyword.length());

                    if (stopIndex != -1 && stopIndex < endIndex) {
                        endIndex = stopIndex;
                    }
                }

                return text.substring(startIndex, endIndex).trim();
            }
        }

        return "Experience Section Not Found";
    }
    private String extractFileText(MultipartFile file) throws Exception {

        if ("application/pdf".equals(file.getContentType())) {
            return extractTextFromPDF(file);
        } else if ("text/plain".equals(file.getContentType())) {
            return new String(file.getBytes(), StandardCharsets.UTF_8);
        } else {
            throw new RuntimeException("Unsupported file type");
        }
    }
    private String cleanText(String text) {
        return text
                .replace("\0", "")
                .replaceAll("[^a-zA-Z0-9+#. ]", " ")
                .replaceAll("\\b\\d+\\b", "") // remove numbers
                .replaceAll("\\s+", " ")
                .toLowerCase()
                .trim();
    }
    private double calculateExactMatch(Set<String> resumeSkills,
                                       Set<String> jdSkills) {

        if (jdSkills.isEmpty()) return 0.0;

        int matches = 0;

        for (String skill : jdSkills) {
            if (resumeSkills.contains(skill)) {
                matches++;
            }
        }

        return (matches / (double) jdSkills.size()) * 100;
    }
    private List<String> generateFeedback(Set<String> jdSkills, Set<String> resumeSkills) {
        List<String> feedback = new ArrayList<>();
        Set<String> missingSkills = new LinkedHashSet<>();

        // Normalize JD and resume skills for comparison
        Set<String> normalizedResumeSkills = new HashSet<>();
        for (String skill : resumeSkills) normalizedResumeSkills.add(normalizeSkill(skill));

        for (String skill : jdSkills) {
            String normalizedJD = normalizeSkill(skill);
            if (!normalizedResumeSkills.contains(normalizedJD)) {
                missingSkills.add(normalizedJD);
            }
        }

        // Overall assessment
        if (!missingSkills.isEmpty()) {
            feedback.add("Overall Assessment: Your resume shows partial alignment with the job requirements.");
            feedback.add("Skill Gap Analysis: The following important skills were identified as missing from your resume — "
                    + String.join(", ", missingSkills) + ".");
            feedback.add("Recommendation: Adding these technologies and demonstrating them through relevant projects can significantly improve your ATS score and job match potential.");
        } else {
            feedback.add("Overall Assessment: Excellent alignment detected between your resume and the job description.");
            feedback.add("Your resume already includes all key technical skills required for this role.");
        }

        // Profile strength suggestion
        if (normalizedResumeSkills.size() < 5) {
            feedback.add("Profile Strength: Consider including more relevant technical skills to better showcase your expertise.");
        }

        feedback.add("Resume Improvement Tip: Highlight project experience where these skills were applied in real-world scenarios.");
        feedback.add("Optimization Tip: Use measurable achievements and action-driven language to make your resume stronger for ATS systems.");

        return feedback;
    }
    private Set<String> extractSkillsFromJD(String jdText) {
        if (jdText == null) jdText = "";

        // 1️⃣ Clean JD text: remove null bytes, keep letters, numbers, +, #, ., spaces
        String cleanedText = jdText
                .replace("\0", "")
                .replaceAll("[^a-zA-Z0-9+#. ]", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase()
                .trim();

        Set<String> extractedSkills = new LinkedHashSet<>(); // Maintain order

        // 2️⃣ Match known VALID_SKILLS
        for (String skill : VALID_SKILLS) {
            String normalizedSkill = normalizeSkill(skill);
            String compactSkill = normalizedSkill.replace(" ", "");

            if (cleanedText.contains(normalizedSkill) || cleanedText.contains(compactSkill)) {
                extractedSkills.add(normalizedSkill); // Always use normalized form
            }
        }

        // 3️⃣ Fallback: extract top 10 meaningful tokens if no known skills found
        if (extractedSkills.isEmpty()) {
            String[] tokens = cleanedText.split("\\s+");
            for (String word : tokens) {
                if (word.length() > 3 && !STOPWORDS.contains(word)) {
                    extractedSkills.add(word);
                }
                if (extractedSkills.size() >= 10) break;
            }
        }

        return extractedSkills;
    }
    private String normalizeSkill(String skill) {
        if (skill == null) return "";
        skill = skill.toLowerCase().trim();
        switch(skill) {
            case "java script": return "javascript";
            case "reactjs":
            case "react.js": return "react";
            case "rest api": return "rest";
            case "postgres sql": return "postgresql";
            case "c#": return "csharp";
            case "node.js": return "node";
            case "springboot": return "spring boot";
            default: return skill;
        }
    }
    private Set<String> extractSkillsFromResume(String resumeText, Set<String> jdSkills) {
        if (resumeText == null) resumeText = "";

        String cleanedResume = resumeText
                .replace("\0", "")
                .replaceAll("[^a-zA-Z0-9+#. ]", " ")
                .replaceAll("\\s+", " ")
                .toLowerCase()
                .trim();

        Set<String> resumeWords = new HashSet<>(Arrays.asList(cleanedResume.split("\\s+")));

        Set<String> allSkills = new HashSet<>();
        for (String skill : VALID_SKILLS) allSkills.add(normalizeSkill(skill));
        for (String skill : jdSkills) allSkills.add(normalizeSkill(skill));

        Set<String> matchedSkills = new LinkedHashSet<>();

        for (String skill : allSkills) {
            String normalizedSkill = normalizeSkill(skill);

            if (normalizedSkill.contains(" ")) {
                // Multi-word skill: check if **all words present in resume**
                String[] words = normalizedSkill.split(" ");
                boolean allPresent = true;
                for (String w : words) {
                    if (!resumeWords.contains(w)) {
                        allPresent = false;
                        break;
                    }
                }
                if (allPresent) matchedSkills.add(normalizedSkill);
            } else {
                // Single-word skill
                if (resumeWords.contains(normalizedSkill)) {
                    matchedSkills.add(normalizedSkill);
                }
            }
        }

        return matchedSkills;
    }

}