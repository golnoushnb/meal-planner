package uk.ac.ed.inf.mealplanner.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ingredients")
@JsonIgnoreProperties(ignoreUnknown = true)
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Which student this ingredient belongs to
    // Kafka uses this as the message key to ensure
    // all events for the same student go to the same partition
    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String quantity;

    private String unit;

    // The expiry date — used by the daily scheduler
    // to detect expiring ingredients and publish Kafka events
    @Column(nullable = false)
    private LocalDate expiryDate;

    @Column(nullable = false)
    private LocalDateTime addedAt;

    @PrePersist
    public void prePersist() {
        this.addedAt = LocalDateTime.now();
    }

    @JsonIgnore
    public long daysUntilExpiry() {
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), this.expiryDate);
    }

    @JsonIgnore
    public boolean isExpiringSoon() {
        return daysUntilExpiry() <= 2;
    }
}