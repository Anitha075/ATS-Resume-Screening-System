package com.Anitha.ATS.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Getter
@Setter
public class JobRole {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String roleName;

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> requiredSkills;
    public JobRole(Long id) {
        this.id = id;
    }

}
