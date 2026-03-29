package com.Anitha.ATS.repository;

import com.Anitha.ATS.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume,Long> {
    List<Resume> findByJobRoleIdOrderByAtsScoreDesc(Long jobRoleId);
    Optional<Resume> findByEmail(String email);
}
