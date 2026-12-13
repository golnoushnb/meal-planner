package uk.ac.ed.inf.mealplanner.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uk.ac.ed.inf.mealplanner.model.MealPlan;
import uk.ac.ed.inf.mealplanner.service.MealPlanService;

import java.util.List;

@RestController
@RequestMapping("/api/meal-plans")
@RequiredArgsConstructor
public class MealPlanController {

    private final MealPlanService mealPlanService;

    // Request a weekly meal plan
    // POST /api/meal-plans/generate
    @PostMapping("/generate")
    public ResponseEntity<String> generateWeeklyPlan() {
        mealPlanService.requestWeeklyMealPlan();
        return ResponseEntity.ok("Weekly meal plan request published to Kafka — agents are working!");
    }

    // Get all meal plans
    // GET /api/meal-plans
    @GetMapping
    public ResponseEntity<List<MealPlan>> getAllMealPlans() {
        return ResponseEntity.ok(mealPlanService.getAllMealPlans());
    }

    // Get the latest meal plan
    // GET /api/meal-plans/latest
    @GetMapping("/latest")
    public ResponseEntity<MealPlan> getLatestMealPlan() {
        MealPlan plan = mealPlanService.getLatestMealPlan();
        if (plan == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(plan);
    }
}