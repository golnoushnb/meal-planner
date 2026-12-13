package uk.ac.ed.inf.mealplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.ac.ed.inf.mealplanner.model.MealPlan;

import java.util.List;

@Repository
public interface MealPlanRepository extends JpaRepository<MealPlan, Long> {

    // Get all weekly plans — shown in dashboard history
    List<MealPlan> findByPlanTypeOrderByGeneratedAtDesc(String planType);

    // Get the most recent meal plan of any type
    MealPlan findTopByOrderByGeneratedAtDesc();
}