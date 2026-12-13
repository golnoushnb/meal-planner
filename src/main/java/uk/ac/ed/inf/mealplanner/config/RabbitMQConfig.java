package uk.ac.ed.inf.mealplanner.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Queue names
    public static final String MEAL_PLAN_READY_QUEUE = "meal-plan-ready";
    public static final String EXPIRY_ALERT_QUEUE = "expiry-alert";

    // Exchange name
    public static final String MEAL_PLANNER_EXCHANGE = "meal-planner-exchange";

    // Routing keys
    public static final String MEAL_PLAN_ROUTING_KEY = "meal.plan.ready";
    public static final String EXPIRY_ALERT_ROUTING_KEY = "ingredient.expiring";

    // ─────────────────────────────────────────
    // QUEUES
    // meal-plan-ready: notifies student when
    // their weekly meal plan is generated
    //
    // expiry-alert: notifies student when an
    // ingredient is about to expire
    // ─────────────────────────────────────────
    @Bean
    public Queue mealPlanReadyQueue() {
        return new Queue(MEAL_PLAN_READY_QUEUE, true);
    }

    @Bean
    public Queue expiryAlertQueue() {
        return new Queue(EXPIRY_ALERT_QUEUE, true);
    }

    // ─────────────────────────────────────────
    // EXCHANGE
    // Direct exchange routes messages to the
    // correct queue based on routing key
    // ─────────────────────────────────────────
    @Bean
    public DirectExchange mealPlannerExchange() {
        return new DirectExchange(MEAL_PLANNER_EXCHANGE);
    }

    // ─────────────────────────────────────────
    // BINDINGS
    // Connect queues to exchange via routing keys
    // ─────────────────────────────────────────
    @Bean
    public Binding mealPlanBinding() {
        return BindingBuilder
                .bind(mealPlanReadyQueue())
                .to(mealPlannerExchange())
                .with(MEAL_PLAN_ROUTING_KEY);
    }

    @Bean
    public Binding expiryAlertBinding() {
        return BindingBuilder
                .bind(expiryAlertQueue())
                .to(mealPlannerExchange())
                .with(EXPIRY_ALERT_ROUTING_KEY);
    }

    // Use SimpleMessageConverter — no deprecated classes
    @Bean
    public MessageConverter messageConverter() {
        return new SimpleMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}