package uk.ac.ed.inf.mealplanner.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import uk.ac.ed.inf.mealplanner.model.Ingredient;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaudeAgentService {

    @Value("${claude.api.key}")
    private String apiKey;

    @Value("${claude.api.url}")
    private String apiUrl;

    @Value("${claude.model}")
    private String model;

    private final WebClient.Builder webClientBuilder;

    public String callRecipeAgent(List<Ingredient> ingredients, String triggerIngredient) {
        return callClaude(buildRecipePrompt(ingredients, triggerIngredient), "Recipe Agent");
    }

    public String callNutritionAgent(List<Ingredient> ingredients, String recipePlan) {
        return callClaude(buildNutritionPrompt(recipePlan), "Nutrition Agent");
    }

    public String callExpiryAgent(List<Ingredient> ingredients, String recipePlan) {
        return callClaude(buildExpiryPrompt(ingredients, recipePlan), "Expiry Agent");
    }

    public String callPortionAgent(String recipePlan) {
        return callClaude(buildPortionPrompt(recipePlan), "Portion Agent");
    }

    public String mergePlans(String recipePlan, String nutritionFeedback,
                             String expiryPlan, String portionPlan,
                             List<Ingredient> ingredients) {
        return callClaude(buildMergePrompt(recipePlan, nutritionFeedback, expiryPlan, portionPlan, ingredients), "Merger Agent");
    }

    private String buildRecipePrompt(List<Ingredient> ingredients, String triggerIngredient) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a recipe creator for students. Your ONLY job is to create meals using the EXACT ingredients listed below.\n\n");
        sb.append("STRICT RULES:\n");
        sb.append("1. You can ONLY use ingredients from the list below. NO exceptions.\n");
        sb.append("2. Do NOT add banana, apple, spinach, frozen vegetables, or ANY other ingredient not in the list.\n");
        sb.append("3. Salt, pepper, and cooking oil are the ONLY allowed additions not in the list.\n");
        sb.append("4. If you cannot make a meal with the listed ingredients, combine what is available simply.\n\n");

        sb.append("AVAILABLE INGREDIENTS (use ONLY these):\n");
        for (Ingredient i : ingredients) {
            sb.append("- ").append(i.getName())
                    .append(": ").append(i.getQuantity()).append(" ").append(i.getUnit() != null ? i.getUnit() : "")
                    .append(" (expires: ").append(i.getExpiryDate()).append(")\n");
        }

        if (triggerIngredient != null) {
            sb.append("\nURGENT: ").append(triggerIngredient).append(" is expiring soon. Build the meal around it.\n");
            sb.append("Suggest ONE meal using ONLY the ingredients above.\n");
        } else {
            sb.append("\nCreate a 7-day meal plan using ONLY the ingredients above.\n");
            sb.append("Spread ingredient usage across the week to minimise waste.\n");
        }

        sb.append("\nFor each day write:\n");
        sb.append("## Day N: [Meal Name]\n");
        sb.append("Ingredients: [list only from the available ingredients above with quantities]\n");
        sb.append("Steps:\n1. ...\n2. ...\n\n");

        sb.append("After all days, write this section EXACTLY:\n");
        sb.append("INGREDIENT_USAGE:\n");
        sb.append("[ingredient name]: [total quantity used] [unit]\n");
        sb.append("List ONLY ingredients from the available list that were actually used.\n");
        sb.append("Do NOT list banana, apple, spinach or anything not in the available list.\n\n");
        sb.append("Output plain text only. No markdown bold or stars.");

        return sb.toString();
    }

    private String buildNutritionPrompt(String recipePlan) {
        return "You are a nutrition expert. Review this meal plan briefly.\n" +
                "In 3 sentences max, comment on nutritional balance for a student.\n" +
                "Do not suggest adding new ingredients.\n\n" +
                "Meal plan:\n" + recipePlan;
    }

    private String buildExpiryPrompt(List<Ingredient> ingredients, String recipePlan) {
        StringBuilder sb = new StringBuilder();
        sb.append("Reorder the days in this meal plan so ingredients expiring soonest appear in earlier days.\n");
        sb.append("Do not change the meals themselves, only reorder the days.\n");
        sb.append("Keep the INGREDIENT_USAGE section at the end unchanged.\n\n");
        sb.append("Expiry dates:\n");
        for (Ingredient i : ingredients) {
            sb.append("- ").append(i.getName()).append(": expires ").append(i.getExpiryDate()).append("\n");
        }
        sb.append("\nMeal plan to reorder:\n").append(recipePlan);
        return sb.toString();
    }

    private String buildPortionPrompt(String recipePlan) {
        return "Adjust all ingredient quantities in this meal plan for exactly ONE person.\n" +
                "Do not add or remove any ingredients.\n" +
                "Keep the INGREDIENT_USAGE section at the end with updated quantities.\n\n" +
                "Meal plan:\n" + recipePlan;
    }

    private String buildMergePrompt(String recipePlan, String nutritionFeedback,
                                    String expiryPlan, String portionPlan,
                                    List<Ingredient> ingredients) {
        StringBuilder sb = new StringBuilder();
        sb.append("Combine these meal plan versions into one final clean plan.\n");
        sb.append("Use the expiry-ordered version as the base, apply portion adjustments.\n");
        sb.append("IMPORTANT: Do not add any ingredients not in this list:\n");
        for (Ingredient i : ingredients) {
            sb.append("- ").append(i.getName()).append("\n");
        }
        sb.append("\nFormat each day as:\n");
        sb.append("## Day N: [Meal Name]\n");
        sb.append("Ingredients: [with quantities]\n");
        sb.append("Steps:\n1. ...\n\n");
        sb.append("After all days include:\n");
        sb.append("INGREDIENT_USAGE:\n");
        sb.append("[name]: [total used] [unit]\n\n");
        sb.append("Then:\nSHOPPING_LIST:\n[only things genuinely missing that the student actually needs]\n\n");
        sb.append("Expiry ordered plan:\n").append(expiryPlan).append("\n\n");
        sb.append("Portion plan:\n").append(portionPlan).append("\n\n");
        sb.append("Nutrition note:\n").append(nutritionFeedback);
        return sb.toString();
    }

    private String callClaude(String prompt, String agentName) {
        log.info("Calling Claude API - {}", agentName);

        int maxRetries = 3;
        int retryDelay = 10000; // 10 seconds between retries

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                Thread.sleep(1000); // base delay between agents

                WebClient client = webClientBuilder.build();
                Map<String, Object> requestBody = Map.of(
                        "model", model,
                        "max_tokens", 1500,
                        "messages", List.of(Map.of("role", "user", "content", prompt))
                );

                Map response = client.post()
                        .uri(apiUrl)
                        .header("x-api-key", apiKey)
                        .header("anthropic-version", "2023-06-01")
                        .header("Content-Type", "application/json")
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();

                if (response != null && response.containsKey("content")) {
                    List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");
                    if (!content.isEmpty()) {
                        String result = (String) content.get(0).get("text");
                        log.info("{} completed successfully", agentName);
                        return result;
                    }
                }
                return "Agent returned empty response";

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return "Agent interrupted";
            } catch (Exception e) {
                String error = e.getMessage();
                log.warn("{} attempt {}/{} failed: {}", agentName, attempt, maxRetries, error);

                if (attempt < maxRetries) {
                    try {
                        log.info("{} retrying in {} seconds...", agentName, retryDelay / 1000);
                        Thread.sleep(retryDelay);
                        retryDelay += 5000; // increase delay each retry
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return "Agent interrupted";
                    }
                } else {
                    log.error("{} failed after {} attempts: {}", agentName, maxRetries, error);
                }
            }
        }
        return "Agent failed after retries";
    }
}