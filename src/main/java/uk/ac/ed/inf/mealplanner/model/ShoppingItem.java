package uk.ac.ed.inf.mealplanner.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "shopping_items")
public class ShoppingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    // The ingredient that ran out
    private String name;
    private String unit;

    // Why it ended up here
    // USED_UP = student marked it as finished
    // EXPIRED = system detected it expired
    private String reason;

    private LocalDateTime addedAt;

    private boolean bought;

    @PrePersist
    public void prePersist() {
        this.addedAt = LocalDateTime.now();
        this.bought = false;
    }
}