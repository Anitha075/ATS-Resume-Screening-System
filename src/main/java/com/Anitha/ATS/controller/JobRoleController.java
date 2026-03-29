package com.Anitha.ATS.controller;

import com.Anitha.ATS.entity.JobRole;
import com.Anitha.ATS.repository.JobRoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/jobroles")
@CrossOrigin(origins = "http://localhost:3000")
public class JobRoleController {
    @Autowired
    private JobRoleRepository jobRoleRepository;
    public JobRoleController(JobRoleRepository jobRoleRepository) {
        this.jobRoleRepository = jobRoleRepository;
    }

    @GetMapping
    public List<JobRole> getAllJobRoles() {
        return jobRoleRepository.findAll();
    }

    @PostMapping
    public JobRole createJobRole(@RequestBody JobRole jobRole) {
        return jobRoleRepository.save(jobRole);
    }
}
