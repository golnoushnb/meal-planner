package uk.ac.ed.inf.mealplanner.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uk.ac.ed.inf.mealplanner.model.Ingredient;
import uk.ac.ed.inf.mealplanner.model.ShoppingItem;
import uk.ac.ed.inf.mealplanner.service.IngredientService;

import java.util.List;

@RestController
@RequestMapping("/api/ingredients")
@RequiredArgsConstructor
public class IngredientController {

    private final IngredientService ingredientService;

    // Add a new ingredient
    // POST /api/ingredients?userId=student-001
    @PostMapping
    public ResponseEntity<Ingredient> addIngredient(
            @RequestBody Ingredient ingredient,
            @RequestParam(defaultValue = "student-001") String userId) {
        ingredient.setUserId(userId);
        return ResponseEntity.ok(ingredientService.addIngredient(ingredient));
    }

    // Get all ingredients for a student
    // GET /api/ingredients?userId=student-001
    @GetMapping
    public ResponseEntity<List<Ingredient>> getAllIngredients(
            @RequestParam(defaultValue = "student-001") String userId) {
        return ResponseEntity.ok(ingredientService.getIngredientsByUser(userId));
    }

    // Mark ingredient as used up — moves to shopping list
    // POST /api/ingredients/{id}/used-up
    @PostMapping("/{id}/used-up")
    public ResponseEntity<String> markAsUsedUp(@PathVariable Long id) {
        ingredientService.markAsUsedUp(id);
        return ResponseEntity.ok("Ingredient marked as used up and added to shopping list");
    }

    // Delete ingredient without adding to shopping list
    // DELETE /api/ingredients/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteIngredient(@PathVariable Long id) {
        ingredientService.deleteIngredient(id);
        return ResponseEntity.ok("Ingredient deleted");
    }

    // Get shopping list for a student
    // GET /api/ingredients/shopping-list?userId=student-001
    @GetMapping("/shopping-list")
    public ResponseEntity<List<ShoppingItem>> getShoppingList(
            @RequestParam(defaultValue = "student-001") String userId) {
        return ResponseEntity.ok(ingredientService.getShoppingList(userId));
    }

    // Mark shopping item as bought
    // POST /api/ingredients/shopping-list/{id}/bought
    @PostMapping("/shopping-list/{id}/bought")
    public ResponseEntity<String> markAsBought(@PathVariable Long id) {
        ingredientService.markAsBought(id);
        return ResponseEntity.ok("Item marked as bought");
    }

    // Trigger expiry check for all students
    // POST /api/ingredients/check-expiry
    @PostMapping("/check-expiry")
    public ResponseEntity<String> triggerExpiryCheck() {
        ingredientService.triggerExpiryCheck();
        return ResponseEntity.ok("Expiry check triggered for all students");
    }
}