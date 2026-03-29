package com.Anitha.ATS.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "resumes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ElementCollection
    private List<String> feedback = new ArrayList<>();

    private String name;

    @Column(unique = true)
    private String email;

    private String phone;

    // 🔥 FIXED
    @JsonIgnore
    @Column(columnDefinition = "TEXT")
    private String education;

    // 🔥 FIXED
    @JsonIgnore
    @Column(columnDefinition = "TEXT")
    private String experience;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "resume_skills",
            joinColumns = @JoinColumn(name = "resume_id")
    )
    @JsonIgnore
    @Column(name = "skill")
    private Set<String> skills = new HashSet<>();

    // 🔥 Already Correct
    @JsonIgnore
    @Column(columnDefinition = "TEXT")
    private String resumeText;

    private Double atsScore;
    private Double exactScore;
    private Double semanticScore;
    private String matchLevel;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "job_role_id")
    private JobRole jobRole;
}


