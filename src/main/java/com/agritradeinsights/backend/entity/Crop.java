package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.Season;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.URL; // For URL validation

import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "crops")
@Getter
@Setter
@NoArgsConstructor
public class Crop {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Size(max = 255)
    private String description;

    @Size(max = 50)
    private String category;

    // --- NEW FIELD ---
    @Size(max = 2048) // Allow long URLs
    @URL // Basic URL format validation
    @Column(name = "image_url", length = 2048) // DB column name
    private String imageUrl; // Java field name

    @OneToMany(mappedBy = "crop", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<CropVariety> varieties = new ArrayList<>();

    public Crop(String name, String description, String category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public Integer getCropYearFromDate(LocalDate date) {
        if (date == null) return null;
        return date.getYear();
    }

    public Season getSeasonFromDate(LocalDate date) {
        if (date == null) return Season.UNKNOWN;
        Month month = date.getMonth();
        // Simplified season determination based on typical Indian calendar
        // Adjust this logic based on your specific regional/crop definitions
        if (month.getValue() >= Month.JUNE.getValue() && month.getValue() <= Month.OCTOBER.getValue()) {
            return Season.MONSOON; // Kharif
        } else if (month.getValue() >= Month.NOVEMBER.getValue() || month.getValue() <= Month.MARCH.getValue()) {
            return Season.WINTER; // Rabi
        } else if (month.getValue() >= Month.APRIL.getValue() && month.getValue() <= Month.JUNE.getValue()) {
            // This overlaps slightly, Zaid/Summer can be tricky.
            // Prioritize Summer if it's distinct from early Kharif.
            return Season.SUMMER; // Zaid / Summer
        }
        return Season.UNKNOWN;
    }
}
