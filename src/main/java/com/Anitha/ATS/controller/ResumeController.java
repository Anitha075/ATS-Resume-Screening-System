package com.Anitha.ATS.controller;

import com.Anitha.ATS.entity.Resume;
import com.Anitha.ATS.service.ResumeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resumes")
@CrossOrigin(origins = "http://localhost:3000")
public class ResumeController {
    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping
    public List<Resume> getAllResumes() {
        return resumeService.getAllResumes();
    }


    @PostMapping
    public Resume saveResume(@RequestBody Resume resume) {
        return resumeService.saveResume(resume);
    }
    @GetMapping("/rank/{jobRoleId}")
    public List<Resume> getRankedResumes(@PathVariable Long jobRoleId) {
        return resumeService.getRankedResumes(jobRoleId);
    }
    @PostMapping("/analyze")
    public Map<String, Object> analyzeResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam("jobRoleId") Long jobRoleId) throws Exception {

        return resumeService.processResumeFile(file, jobRoleId);
    }
    @PostMapping("/analyze-dynamic")
    public ResponseEntity<?> analyzeDynamic(
            @RequestParam("resumeFile") MultipartFile resumeFile,
            @RequestParam("jdFile") MultipartFile jdFile
    ) throws Exception {

        return ResponseEntity.ok(
                resumeService.processDynamicAnalysis(resumeFile, jdFile)
        );
    }
}
