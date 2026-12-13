package uk.ac.ed.inf.mealplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import uk.ac.ed.inf.mealplanner.model.Ingredient;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    // Find all ingredients for a specific student
    List<Ingredient> findByUserId(String userId);

    // Find ingredients expiring within next 2 days for a specific student
    @Query("SELECT i FROM Ingredient i WHERE i.expiryDate <= :twoDaysFromNow AND i.userId = :userId ORDER BY i.expiryDate ASC")
    List<Ingredient> findExpiringSoonByUser(LocalDate twoDaysFromNow, String userId);

    // Find ingredient by name for a specific student
    List<Ingredient> findByNameIgnoreCaseAndUserId(String name, String userId);
}