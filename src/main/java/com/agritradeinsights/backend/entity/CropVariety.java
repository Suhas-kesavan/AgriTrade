package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "crop_varieties", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"name", "crop_id"}) // Variety name unique within a crop
})
@Getter
@Setter
@NoArgsConstructor
public class CropVariety {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @Size(max = 255)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_id", nullable = false)
    private Crop crop;

    public CropVariety(String name, String description, Crop crop) {
        this.name = name;
        this.description = description;
        this.crop = crop;
    }

}
