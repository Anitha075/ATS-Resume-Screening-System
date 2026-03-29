package com.Anitha.ATS.service;

import com.Anitha.ATS.entity.Resume;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface ResumeService {

    Resume saveResume(Resume resume);

    List<Resume> getRankedResumes(Long jobRoleId);

    List<Resume> getAllResumes();

    Resume getResumeById(Long id);

    Map<String, Object> processResumeFile(MultipartFile file, Long jobRoleId) throws Exception;
    Map<String, Object> processDynamicAnalysis(
            MultipartFile resumeFile,
            MultipartFile jdFile) throws Exception;


}

