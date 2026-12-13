package uk.ac.ed.inf.mealplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import uk.ac.ed.inf.mealplanner.model.Ingredient;
import uk.ac.ed.inf.mealplanner.model.IngredientExpiringEvent;
import uk.ac.ed.inf.mealplanner.model.ShoppingItem;
import uk.ac.ed.inf.mealplanner.repository.IngredientRepository;
import uk.ac.ed.inf.mealplanner.repository.ShoppingItemRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngredientService {

    private final IngredientRepository ingredientRepository;
    private final ShoppingItemRepository shoppingItemRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String EXPIRY_TOPIC = "ingredient-expiring";

    // ─────────────────────────────────────────
    // Add a new ingredient
    // ─────────────────────────────────────────
    public Ingredient addIngredient(Ingredient ingredient) {
        Ingredient saved = ingredientRepository.save(ingredient);
        updateRedisCache(saved.getUserId());
        log.info("Added ingredient: {} for student: {}", saved.getName(), saved.getUserId());
        return saved;
    }

    // ─────────────────────────────────────────
    // Get all ingredients for a specific student
    // ─────────────────────────────────────────
    public List<Ingredient> getIngredientsByUser(String userId) {
        return ingredientRepository.findByUserId(userId);
    }

    // ─────────────────────────────────────────
    // Mark an ingredient as used up
    // Removes from fridge and adds to shopping list
    // ─────────────────────────────────────────
    public void markAsUsedUp(Long id) {
        ingredientRepository.findById(id).ifPresent(ingredient -> {
            // Add to shopping list so student knows to buy more
            ShoppingItem shoppingItem = ShoppingItem.builder()
                    .userId(ingredient.getUserId())
                    .name(ingredient.getName())
                    .unit(ingredient.getUnit())
                    .reason("USED_UP")
                    .build();
            shoppingItemRepository.save(shoppingItem);

            // Remove from fridge
            ingredientRepository.deleteById(id);
            updateRedisCache(ingredient.getUserId());

            log.info("Ingredient {} marked as used up for student: {}",
                    ingredient.getName(), ingredient.getUserId());
        });
    }

    // ─────────────────────────────────────────
    // Delete ingredient without adding to shopping list
    // ─────────────────────────────────────────
    public void deleteIngredient(Long id) {
        ingredientRepository.findById(id).ifPresent(ingredient -> {
            ingredientRepository.deleteById(id);
            updateRedisCache(ingredient.getUserId());
            log.info("Deleted ingredient: {}", ingredient.getName());
        });
    }

    // ─────────────────────────────────────────
    // Get shopping list for a student
    // ─────────────────────────────────────────
    public List<ShoppingItem> getShoppingList(String userId) {
        return shoppingItemRepository.findByUserIdAndBoughtFalseOrderByAddedAtDesc(userId);
    }

    // ─────────────────────────────────────────
    // Mark a shopping item as bought
    // Removes from shopping list
    // ─────────────────────────────────────────
    public void markAsBought(Long shoppingItemId) {
        shoppingItemRepository.findById(shoppingItemId).ifPresent(item -> {
            item.setBought(true);
            shoppingItemRepository.save(item);
            log.info("Shopping item {} marked as bought", item.getName());
        });
    }

    // ─────────────────────────────────────────
    // SCHEDULED: Runs every day at 8am
    // Checks ALL students' ingredients for expiry
    // ─────────────────────────────────────────
    @Scheduled(cron = "0 0 8 * * *")
    public void checkExpiringIngredients() {
        log.info("Running daily expiry check for all students...");

        List<String> userIds = ingredientRepository.findAll()
                .stream()
                .map(Ingredient::getUserId)
                .distinct()
                .collect(Collectors.toList());

        int total = 0;
        for (String userId : userIds) {
            LocalDate twoDaysFromNow = LocalDate.now().plusDays(2);
            List<Ingredient> expiring = ingredientRepository
                    .findExpiringSoonByUser(twoDaysFromNow, userId);
            for (Ingredient ingredient : expiring) {
                publishExpiryEvent(ingredient, userId);
                total++;
            }
        }

        log.info("Published {} expiry events across {} students", total, userIds.size());
    }

    public void triggerExpiryCheck() {
        checkExpiringIngredients();
    }

    private void publishExpiryEvent(Ingredient ingredient, String userId) {
        try {
            IngredientExpiringEvent event = IngredientExpiringEvent.builder()
                    .ingredientName(ingredient.getName())
                    .quantity(ingredient.getQuantity())
                    .unit(ingredient.getUnit())
                    .expiryDate(ingredient.getExpiryDate())
                    .daysUntilExpiry(ingredient.daysUntilExpiry())
                    .alertFiredAt(LocalDateTime.now())
                    .build();

            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(EXPIRY_TOPIC, userId, json);
            log.info("Published expiry event for student: {} - ingredient: {}",
                    userId, ingredient.getName());
        } catch (Exception e) {
            log.error("Failed to publish expiry event: {}", e.getMessage());
        }
    }

    private void updateRedisCache(String userId) {
        try {
            List<Ingredient> ingredients = ingredientRepository.findByUserId(userId);
            String json = objectMapper.writeValueAsString(ingredients);
            redisTemplate.opsForValue().set("ingredients:" + userId, json);
            log.info("Updated Redis cache for student: {}", userId);
        } catch (Exception e) {
            log.error("Failed to update Redis cache: {}", e.getMessage());
        }
    }
}