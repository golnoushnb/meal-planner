package uk.ac.ed.inf.mealplanner.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MealPlanRequestedEvent {

    private String requestId;
    private String planType;
    private List<Ingredient> availableIngredients;
    private String triggerIngredient;
    private LocalDateTime requestedAt;
}