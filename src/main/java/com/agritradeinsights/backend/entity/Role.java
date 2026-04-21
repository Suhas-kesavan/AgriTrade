package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.agritradeinsights.backend.entity.enums.ERole;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING) // Store role name as string
    @Column(length = 25, unique = true, nullable = false)
    private ERole name; // Use an Enum for predefined roles

    public Role(ERole name) {
        this.name = name;
    }
    // Consider overriding equals() and hashCode() based on 'name'
}
