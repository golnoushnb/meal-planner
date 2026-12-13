-- Ingredients table
-- Stores everything the student has at home
CREATE TABLE IF NOT EXISTS ingredients (
                                           id SERIAL PRIMARY KEY,
                                           name VARCHAR(100) NOT NULL,
    quantity VARCHAR(50) NOT NULL,
    unit VARCHAR(30),
    expiry_date DATE NOT NULL,
    added_at TIMESTAMP DEFAULT NOW()
    );

-- Meal plans table
-- Stores all generated meal plans
CREATE TABLE IF NOT EXISTS meal_plans (
                                          id SERIAL PRIMARY KEY,
                                          plan_type VARCHAR(20) NOT NULL,  -- 'WEEKLY' or 'EXPIRY_ALERT'
    trigger_ingredient VARCHAR(100), -- which ingredient triggered expiry alert
    plan_content TEXT NOT NULL,      -- full meal plan from Claude
    recipes TEXT,                    -- recipes generated
    shopping_list TEXT,              -- anything missing
    generated_at TIMESTAMP DEFAULT NOW()
    );

-- Meal history table
-- Tracks which meals were cooked to avoid repetition
CREATE TABLE IF NOT EXISTS meal_history (
                                            id SERIAL PRIMARY KEY,
                                            meal_name VARCHAR(200) NOT NULL,
    cooked_at TIMESTAMP DEFAULT NOW()
    );

-- Expiry alerts table
-- Audit trail of all expiry alerts fired
CREATE TABLE IF NOT EXISTS expiry_alerts (
                                             id SERIAL PRIMARY KEY,
                                             ingredient_name VARCHAR(100) NOT NULL,
    expiry_date DATE NOT NULL,
    days_until_expiry INT NOT NULL,
    alert_fired_at TIMESTAMP DEFAULT NOW()
    );