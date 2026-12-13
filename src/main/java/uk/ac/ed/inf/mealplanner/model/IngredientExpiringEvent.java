package uk.ac.ed.inf.mealplanner.model;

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
public class IngredientExpiringEvent {

    private String ingredientName;
    private String quantity;
    private String unit;
    private LocalDate expiryDate;
    private long daysUntilExpiry;
    private LocalDateTime alertFiredAt;
}