package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "settings")
@Getter
@Setter
@NoArgsConstructor
public class Setting {

    @Id
    @NotBlank
    @Size(max = 100)
    @Column(name = "setting_key", length = 100, unique = true, nullable = false)
    private String settingKey;

    @Lob
    @Column(name = "setting_value", columnDefinition = "TEXT")
    private String settingValue;

    @Size(max = 255)
    @Column(length = 255)
    private String description;

    // --- NEW FIELD ---
    @Column(name = "is_editable", nullable = false)
    private boolean editable = true; // Default to true

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Setting(String settingKey, String settingValue, String description, boolean editable) {
        this.settingKey = settingKey;
        this.settingValue = settingValue;
        this.description = description;
        this.editable = editable; // Set editable status
    }
    // Overload for default editable=true
    public Setting(String settingKey, String settingValue, String description) {
        this(settingKey, settingValue, description, true);
    }


    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Setting setting = (Setting) o;
        return Objects.equals(settingKey, setting.settingKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(settingKey);
    }
}
