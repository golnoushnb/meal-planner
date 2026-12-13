package uk.ac.ed.inf.mealplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import uk.ac.ed.inf.mealplanner.config.RabbitMQConfig;
import uk.ac.ed.inf.mealplanner.model.Ingredient;
import uk.ac.ed.inf.mealplanner.model.IngredientExpiringEvent;
import uk.ac.ed.inf.mealplanner.model.MealPlan;
import uk.ac.ed.inf.mealplanner.model.MealPlanRequestedEvent;
import uk.ac.ed.inf.mealplanner.model.ShoppingItem;
import uk.ac.ed.inf.mealplanner.repository.IngredientRepository;
import uk.ac.ed.inf.mealplanner.repository.MealPlanRepository;
import uk.ac.ed.inf.mealplanner.repository.ShoppingItemRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MealPlanService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final IngredientRepository ingredientRepository;
    private final MealPlanRepository mealPlanRepository;
    private final ShoppingItemRepository shoppingItemRepository;
    private final ClaudeAgentService claudeAgentService;
    private final ObjectMapper objectMapper;

    private static final String MEAL_PLAN_REQUESTED_TOPIC = "meal-plan-requested";

    // ─────────────────────────────────────────
    // Request a weekly meal plan
    // Publishes event to Kafka
    // ─────────────────────────────────────────
    public void requestWeeklyMealPlan() {
        List<Ingredient> ingredients = ingredientRepository.findAll();
        if (ingredients.isEmpty()) {
            log.warn("No ingredients found.");
            return;
        }
        try {
            MealPlanRequestedEvent event = MealPlanRequestedEvent.builder()
                    .requestId(UUID.randomUUID().toString())
                    .planType("WEEKLY")
                    .availableIngredients(ingredients)
                    .requestedAt(LocalDateTime.now())
                    .build();
            String json = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(MEAL_PLAN_REQUESTED_TOPIC, event.getRequestId(), json);
            log.info("Published weekly meal plan request: {}", event.getRequestId());
        } catch (Exception e) {
            log.error("Failed to publish meal plan request: {}", e.getMessage());
        }
    }

    // ─────────────────────────────────────────
    // Kafka Consumer: meal plan requests
    // Agents run SEQUENTIALLY to avoid 429
    // ─────────────────────────────────────────
    @KafkaListener(topics = "meal-plan-requested", groupId = "meal-planner-group")
    public void processMealPlanRequest(String message) {
        log.info("Received meal plan request from Kafka");
        try {
            MealPlanRequestedEvent event = objectMapper.readValue(message, MealPlanRequestedEvent.class);
            List<Ingredient> ingredients = event.getAvailableIngredients();
            String triggerIngredient = event.getTriggerIngredient();
            String planType = event.getPlanType();

            log.info("Processing {} meal plan with {} ingredients", planType, ingredients.size());

            // SEQUENTIAL — one agent at a time to avoid 429 rate limit
            log.info("Step 1/5 - Recipe Agent");
            String recipePlan = claudeAgentService.callRecipeAgent(ingredients, triggerIngredient);

            log.info("Step 2/5 - Nutrition Agent");
            String nutritionFeedback = claudeAgentService.callNutritionAgent(ingredients, recipePlan);

            log.info("Step 3/5 - Expiry Agent");
            String expiryPlan = claudeAgentService.callExpiryAgent(ingredients, recipePlan);

            log.info("Step 4/5 - Portion Agent");
            String portionPlan = claudeAgentService.callPortionAgent(recipePlan);

            log.info("Step 5/5 - Merger Agent");
            String finalPlan = claudeAgentService.mergePlans(
                    recipePlan, nutritionFeedback, expiryPlan, portionPlan, ingredients);

            // Auto-deduct used ingredients from fridge
            deductUsedIngredients(finalPlan, ingredients);

            // Save to Postgres
            MealPlan mealPlan = MealPlan.builder()
                    .planType(planType)
                    .triggerIngredient(triggerIngredient)
                    .planContent(finalPlan)
                    .recipes(recipePlan)
                    .shoppingList(extractShoppingList(finalPlan))
                    .build();
            mealPlanRepository.save(mealPlan);
            log.info("Meal plan saved to Postgres");

            // Notify via RabbitMQ
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.MEAL_PLANNER_EXCHANGE,
                    RabbitMQConfig.MEAL_PLAN_ROUTING_KEY,
                    "Your meal plan is ready!");

        } catch (Exception e) {
            log.error("Failed to process meal plan request: {}", e.getMessage());
        }
    }

    // ─────────────────────────────────────────
    // Kafka Consumer: expiry events
    // ONLY sends RabbitMQ alert — does NOT
    // auto-trigger Claude to avoid 429 errors
    // Student clicks Generate Plan manually
    // ─────────────────────────────────────────
    @KafkaListener(topics = "ingredient-expiring", groupId = "meal-planner-group")
    public void processExpiryEvent(String message) {
        log.info("Received expiry event from Kafka");
        try {
            IngredientExpiringEvent event = objectMapper.readValue(message, IngredientExpiringEvent.class);
            log.info("Expiry alert: {} expires in {} days",
                    event.getIngredientName(), event.getDaysUntilExpiry());

            // Just notify — no automatic Claude call
            String alert = String.format("⚠️ %s expires in %d day(s)! Generate a meal plan to use it.",
                    event.getIngredientName(), event.getDaysUntilExpiry());

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.MEAL_PLANNER_EXCHANGE,
                    RabbitMQConfig.EXPIRY_ALERT_ROUTING_KEY,
                    alert);

            log.info("Expiry alert sent via RabbitMQ for: {}", event.getIngredientName());
        } catch (Exception e) {
            log.error("Failed to process expiry event: {}", e.getMessage());
        }
    }

    // ─────────────────────────────────────────
    // Parse INGREDIENT_USAGE block and deduct
    // quantities from the fridge automatically
    // If ingredient hits 0 → shopping list
    // ─────────────────────────────────────────
    private void deductUsedIngredients(String planContent, List<Ingredient> ingredients) {
        if (!planContent.contains("INGREDIENT_USAGE")) {
            log.warn("No INGREDIENT_USAGE block found — skipping auto-deduction");
            return;
        }
        try {
            int startIdx = planContent.indexOf("INGREDIENT_USAGE:");
            String usageBlock = planContent.substring(startIdx + "INGREDIENT_USAGE:".length());
            if (usageBlock.contains("SHOPPING_LIST")) {
                usageBlock = usageBlock.substring(0, usageBlock.indexOf("SHOPPING_LIST"));
            }

            Pattern pattern = Pattern.compile(
                    "^-?\\s*([^:]+):\\s*(\\d+(?:\\.\\d+)?)\\s*(\\w+)?", Pattern.MULTILINE);
            Matcher matcher = pattern.matcher(usageBlock);

            while (matcher.find()) {
                String usedName = matcher.group(1).trim().toLowerCase();
                double usedQty;
                try {
                    usedQty = Double.parseDouble(matcher.group(2));
                } catch (NumberFormatException e) {
                    continue;
                }

                // Only deduct ingredients that actually exist in the fridge
                ingredients.stream()
                        .filter(i -> i.getName().toLowerCase().contains(usedName) ||
                                usedName.contains(i.getName().toLowerCase()))
                        .findFirst()
                        .ifPresent(ingredient -> {
                            try {
                                double currentQty = Double.parseDouble(
                                        ingredient.getQuantity().replaceAll("[^0-9.]", ""));
                                double remaining = currentQty - usedQty;

                                if (remaining <= 0) {
                                    log.info("{} fully used up — adding to shopping list", ingredient.getName());
                                    ShoppingItem item = ShoppingItem.builder()
                                            .userId(ingredient.getUserId())
                                            .name(ingredient.getName())
                                            .unit(ingredient.getUnit())
                                            .reason("USED_UP")
                                            .build();
                                    shoppingItemRepository.save(item);
                                    ingredientRepository.deleteById(ingredient.getId());
                                } else {
                                    log.info("{} reduced from {} to {} {}",
                                            ingredient.getName(), currentQty, remaining, ingredient.getUnit());
                                    ingredient.setQuantity(String.valueOf((int) remaining));
                                    ingredientRepository.save(ingredient);
                                }
                            } catch (NumberFormatException e) {
                                log.warn("Could not parse quantity for: {}", ingredient.getName());
                            }
                        });
            }
            log.info("Ingredient deduction complete");
        } catch (Exception e) {
            log.error("Failed to deduct ingredients: {}", e.getMessage());
        }
    }

    public List<MealPlan> getAllMealPlans() {
        return mealPlanRepository.findAll();
    }

    public MealPlan getLatestMealPlan() {
        return mealPlanRepository.findTopByOrderByGeneratedAtDesc();
    }

    private String extractShoppingList(String finalPlan) {
        if (finalPlan.toUpperCase().contains("SHOPPING_LIST")) {
            int index = finalPlan.toUpperCase().indexOf("SHOPPING_LIST");
            return finalPlan.substring(index);
        }
        return "No additional shopping needed";
    }
}