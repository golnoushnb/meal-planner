package uk.ac.ed.inf.mealplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uk.ac.ed.inf.mealplanner.model.ShoppingItem;

import java.util.List;

@Repository
public interface ShoppingItemRepository extends JpaRepository<ShoppingItem, Long> {

    // Get all items to buy for a specific student
    List<ShoppingItem> findByUserIdAndBoughtFalseOrderByAddedAtDesc(String userId);

    // Get all bought items for a specific student
    List<ShoppingItem> findByUserIdAndBoughtTrueOrderByAddedAtDesc(String userId);
}