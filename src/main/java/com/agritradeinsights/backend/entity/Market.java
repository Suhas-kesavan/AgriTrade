package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "markets")
@Getter
@Setter
@NoArgsConstructor
public class Market {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, unique = true, length = 150) // Market names should be unique
    private String name;

    @Size(max = 100)
    @Column(length = 100)
    private String location; // e.g., City or more specific address

    @Size(max = 100)
    @Column(length = 100)
    private String region; // e.g., State, Province, Zone

    @Size(max = 50)
    @Column(length = 50)
    private String type; // e.g., "Wholesale", "Retail", "Regional Hub"

    public Market(String name, String location, String region, String type) {
        this.name = name;
        this.location = location;
        this.region = region;
        this.type = type;
    }
}
