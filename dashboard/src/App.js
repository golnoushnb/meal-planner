import { useState, useEffect } from "react";

const API = "http://localhost:8090/api";
const USER_ID = "student-001";

const styles = `
  @import url('https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,700;1,400&family=DM+Sans:wght@300;400;500&display=swap');

  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { font-family: 'DM Sans', sans-serif; background: #0d0d0d; color: #f0ede8; min-height: 100vh; }

  :root {
    --cream: #f0ede8; --sage: #8aad8a; --amber: #e8a448;
    --red: #c94f4f; --surface: #181818; --border: #2a2a2a;
  }

  .app { max-width: 1200px; margin: 0 auto; padding: 2rem; }

  .header {
    display: flex; justify-content: space-between; align-items: flex-end;
    margin-bottom: 3rem; border-bottom: 1px solid var(--border); padding-bottom: 1.5rem;
  }

  .header h1 { font-family: 'Playfair Display', serif; font-size: 2.4rem; color: var(--cream); letter-spacing: -0.5px; }
  .header p { font-size: 0.85rem; color: #666; margin-top: 0.3rem; }

  .student-badge {
    font-size: 0.75rem; padding: 0.3rem 0.8rem; border-radius: 20px;
    background: rgba(138,173,138,0.1); border: 1px solid rgba(138,173,138,0.3);
    color: var(--sage); margin-top: 0.5rem; display: inline-block;
  }

  .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; }
  .grid-3 { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 1.5rem; }

  .card { background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 1.5rem; }
  .card-full { grid-column: 1 / -1; }
  .card h2 { font-family: 'Playfair Display', serif; font-size: 1.2rem; margin-bottom: 1.2rem; color: var(--cream); }

  .ingredient-item {
    display: flex; justify-content: space-between; align-items: center;
    padding: 0.8rem 0; border-bottom: 1px solid var(--border);
  }
  .ingredient-item:last-child { border-bottom: none; }
  .ingredient-name { font-weight: 500; }
  .ingredient-meta { font-size: 0.8rem; color: #666; margin-top: 0.2rem; }

  .badge { font-size: 0.7rem; padding: 0.2rem 0.6rem; border-radius: 20px; font-weight: 500; }
  .badge-red { background: rgba(201,79,79,0.15); color: var(--red); }
  .badge-amber { background: rgba(232,164,72,0.15); color: var(--amber); }
  .badge-green { background: rgba(138,173,138,0.15); color: var(--sage); }

  .form { display: flex; flex-direction: column; gap: 0.8rem; }
  .form input {
    background: #111; border: 1px solid var(--border); border-radius: 8px;
    padding: 0.7rem 1rem; color: var(--cream); font-family: 'DM Sans', sans-serif;
    font-size: 0.9rem; outline: none; transition: border-color 0.2s;
  }
  .form input:focus { border-color: var(--sage); }
  .form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 0.8rem; }

  .btn {
    padding: 0.7rem 1.4rem; border-radius: 8px; border: none;
    font-family: 'DM Sans', sans-serif; font-size: 0.9rem; font-weight: 500;
    cursor: pointer; transition: opacity 0.2s;
  }
  .btn:hover { opacity: 0.85; }
  .btn:disabled { opacity: 0.4; cursor: not-allowed; }
  .btn-primary { background: var(--sage); color: #0d0d0d; }
  .btn-amber { background: var(--amber); color: #0d0d0d; }
  .btn-red { background: var(--red); color: #fff; }
  .btn-outline { background: transparent; border: 1px solid var(--border); color: var(--cream); }
  .btn-sm { padding: 0.35rem 0.7rem; font-size: 0.75rem; }

  .alert { padding: 0.8rem 1rem; border-radius: 8px; font-size: 0.85rem; margin-bottom: 1rem; }
  .alert-success { background: rgba(138,173,138,0.1); border: 1px solid var(--sage); color: var(--sage); }
  .alert-error { background: rgba(201,79,79,0.1); border: 1px solid var(--red); color: var(--red); }

  .empty { color: #444; font-size: 0.85rem; text-align: center; padding: 1.5rem 0; }

  .status-dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; margin-right: 0.4rem; }
  .dot-green { background: var(--sage); }

  .action-btns { display: flex; gap: 0.4rem; align-items: center; }

  .icon-btn {
    background: none; border: 1px solid var(--border); color: #666;
    cursor: pointer; font-size: 0.75rem; padding: 0.25rem 0.5rem;
    border-radius: 6px; transition: all 0.2s; white-space: nowrap;
  }
  .icon-btn:hover { border-color: #555; color: var(--cream); }
  .icon-btn.used-up:hover { border-color: var(--amber); color: var(--amber); }
  .icon-btn.delete:hover { border-color: var(--red); color: var(--red); }

  .section-actions { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.2rem; }
  .section-actions h2 { margin-bottom: 0; }

  /* Shopping List */
  .shopping-item {
    display: flex; justify-content: space-between; align-items: center;
    padding: 0.7rem 0; border-bottom: 1px solid var(--border);
  }
  .shopping-item:last-child { border-bottom: none; }
  .shopping-item-name { font-weight: 500; font-size: 0.9rem; }
  .shopping-item-reason {
    font-size: 0.72rem; color: #666; margin-top: 0.15rem;
  }
  .shopping-count {
    font-size: 0.75rem; color: var(--amber);
    background: rgba(232,164,72,0.1); border: 1px solid rgba(232,164,72,0.2);
    padding: 0.15rem 0.5rem; border-radius: 10px; margin-left: 0.5rem;
  }

  /* Meal Plan */
  .plan-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.5rem; padding-bottom: 1rem; border-bottom: 1px solid var(--border); }
  .plan-title { font-family: 'Playfair Display', serif; font-size: 1.3rem; color: var(--cream); }
  .plan-meta-badges { display: flex; gap: 0.6rem; flex-wrap: wrap; }
  .plan-badge { font-size: 0.72rem; padding: 0.25rem 0.7rem; border-radius: 20px; background: #222; border: 1px solid var(--border); color: #888; }

  .days-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(290px, 1fr)); gap: 1rem; margin-bottom: 1.5rem; }

  .day-card { background: #111; border: 1px solid var(--border); border-radius: 10px; overflow: hidden; transition: border-color 0.2s; }
  .day-card:hover { border-color: #3a3a3a; }

  .day-card-header { padding: 0.8rem 1rem; background: #161616; border-bottom: 1px solid var(--border); display: flex; align-items: center; gap: 0.8rem; }

  .day-number { width: 28px; height: 28px; border-radius: 50%; background: var(--sage); color: #0d0d0d; font-size: 0.75rem; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }

  .day-meal-name { font-family: 'Playfair Display', serif; font-size: 0.92rem; color: var(--cream); line-height: 1.3; }
  .day-card-body { padding: 1rem; }

  .day-section-label { font-size: 0.65rem; text-transform: uppercase; letter-spacing: 0.08em; color: #555; margin-bottom: 0.4rem; margin-top: 0.8rem; }
  .day-section-label:first-child { margin-top: 0; }

  .ingredients-list { display: flex; flex-wrap: wrap; gap: 0.3rem; }
  .ingredient-chip { font-size: 0.72rem; padding: 0.2rem 0.5rem; border-radius: 4px; background: rgba(138,173,138,0.08); border: 1px solid rgba(138,173,138,0.2); color: var(--sage); }

  .steps-list { list-style: none; display: flex; flex-direction: column; gap: 0.4rem; }
  .step-item { display: flex; gap: 0.6rem; font-size: 0.8rem; color: #aaa; line-height: 1.5; }
  .step-num { width: 18px; height: 18px; border-radius: 50%; background: #222; color: #666; font-size: 0.65rem; display: flex; align-items: center; justify-content: center; flex-shrink: 0; margin-top: 2px; }

  .ai-shopping-section { background: #111; border: 1px solid var(--border); border-radius: 10px; padding: 1.2rem; }
  .ai-shopping-section h3 { font-family: 'Playfair Display', serif; font-size: 1rem; margin-bottom: 0.8rem; color: var(--amber); }
  .ai-shopping-items { display: flex; flex-wrap: wrap; gap: 0.4rem; }
  .ai-shopping-chip { font-size: 0.78rem; padding: 0.3rem 0.7rem; border-radius: 6px; background: rgba(232,164,72,0.08); border: 1px solid rgba(232,164,72,0.2); color: var(--amber); }

  .raw-plan { background: #111; border: 1px solid var(--border); border-radius: 8px; padding: 1.2rem; font-size: 0.82rem; line-height: 1.8; white-space: pre-wrap; max-height: 400px; overflow-y: auto; color: #ccc; }

  .loading-agents { display: flex; flex-direction: column; gap: 0.6rem; margin-bottom: 1.5rem; padding: 1rem; background: #111; border-radius: 8px; border: 1px solid var(--border); }
  .agent-step { display: flex; align-items: center; gap: 0.6rem; font-size: 0.82rem; color: #444; transition: color 0.4s; }
  .agent-step.active { color: var(--sage); }
  .agent-icon { font-size: 1rem; }
`;

function parseMealPlan(text) {
  if (!text) return { days: [], shopping: "" };
  const days = [];
  const dayRegex = /##\s*Day\s*(\d+)[:\s]+([^\n]+)([\s\S]*?)(?=##\s*Day\s*\d+|shopping list|$)/gi;
  let match;
  while ((match = dayRegex.exec(text)) !== null) {
    const dayNum = match[1];
    const mealName = match[2].trim().replace(/\*+/g, "");
    const body = match[3];
    const ingMatch = body.match(/\*{0,2}Ingredients?:?\*{0,2}\s*([^\n]+)/i);
    const ingredients = ingMatch
        ? ingMatch[1].split(",").map(s => s.trim().replace(/\*+/g, "")).filter(Boolean)
        : [];
    const steps = [];
    const stepRegex = /^\s*\d+\.\s+(.+)$/gm;
    let stepMatch;
    while ((stepMatch = stepRegex.exec(body)) !== null) steps.push(stepMatch[1].trim());
    days.push({ dayNum, mealName, ingredients, steps });
  }
  const shopMatch = text.match(/shopping list[:\s]*([\s\S]*?)(?:note:|$)/i);
  return { days, shopping: shopMatch ? shopMatch[1].trim() : "" };
}

function parseShoppingItems(text) {
  if (!text) return [];
  return text.split("\n").map(l => l.replace(/^[-•*\d.]\s*/, "").trim()).filter(l => l.length > 3 && !l.startsWith("#"));
}

function MealPlanDisplay({ plan }) {
  const { days, shopping } = parseMealPlan(plan.planContent);
  const shoppingItems = parseShoppingItems(shopping);
  const generatedDate = new Date(plan.generatedAt).toLocaleDateString("en-GB", {
    weekday: "short", day: "numeric", month: "short", hour: "2-digit", minute: "2-digit"
  });
  if (days.length === 0) return <div className="raw-plan">{plan.planContent}</div>;
  return (
      <div>
        <div className="plan-header">
          <div className="plan-title">
            {plan.planType === "WEEKLY" ? "Your Weekly Meal Plan" : `Use ${plan.triggerIngredient} Tonight`}
          </div>
          <div className="plan-meta-badges">
            <span className="plan-badge">🤖 4 AI agents</span>
            <span className="plan-badge">📅 {generatedDate}</span>
            <span className="plan-badge">{days.length} meals</span>
          </div>
        </div>
        <div className="days-grid">
          {days.map((day, i) => (
              <div className="day-card" key={i}>
                <div className="day-card-header">
                  <div className="day-number">{day.dayNum}</div>
                  <div className="day-meal-name">{day.mealName}</div>
                </div>
                <div className="day-card-body">
                  {day.ingredients.length > 0 && (
                      <>
                        <div className="day-section-label">Ingredients</div>
                        <div className="ingredients-list">
                          {day.ingredients.slice(0, 6).map((ing, j) => (
                              <span className="ingredient-chip" key={j}>{ing}</span>
                          ))}
                          {day.ingredients.length > 6 && <span className="ingredient-chip">+{day.ingredients.length - 6} more</span>}
                        </div>
                      </>
                  )}
                  {day.steps.length > 0 && (
                      <>
                        <div className="day-section-label">Steps</div>
                        <ul className="steps-list">
                          {day.steps.slice(0, 4).map((step, j) => (
                              <li className="step-item" key={j}>
                                <span className="step-num">{j + 1}</span>
                                <span>{step}</span>
                              </li>
                          ))}
                          {day.steps.length > 4 && (
                              <li className="step-item">
                                <span className="step-num">…</span>
                                <span style={{ color: "#555" }}>{day.steps.length - 4} more steps</span>
                              </li>
                          )}
                        </ul>
                      </>
                  )}
                </div>
              </div>
          ))}
        </div>
        {shoppingItems.length > 0 && (
            <div className="ai-shopping-section">
              <h3>🛒 AI Suggested Shopping</h3>
              <div className="ai-shopping-items">
                {shoppingItems.map((item, i) => <span className="ai-shopping-chip" key={i}>{item}</span>)}
              </div>
            </div>
        )}
      </div>
  );
}

function daysUntil(dateStr) {
  return Math.ceil((new Date(dateStr) - new Date()) / (1000 * 60 * 60 * 24));
}

function ExpiryBadge({ date }) {
  const days = daysUntil(date);
  if (days <= 1) return <span className="badge badge-red">Expires tomorrow</span>;
  if (days <= 3) return <span className="badge badge-amber">{days} days left</span>;
  return <span className="badge badge-green">{days} days left</span>;
}

const AGENT_STEPS = [
  { icon: "🍳", label: "Recipe Agent — finding meals from your ingredients..." },
  { icon: "🥦", label: "Nutrition Agent — checking nutritional balance..." },
  { icon: "⏰", label: "Expiry Agent — prioritising expiring items first..." },
  { icon: "🍽️", label: "Portion Agent — adjusting for one person..." },
  { icon: "✨", label: "Merging all outputs into final plan..." },
];

export default function App() {
  const [ingredients, setIngredients] = useState([]);
  const [shoppingList, setShoppingList] = useState([]);
  const [mealPlan, setMealPlan] = useState(null);
  const [loading, setLoading] = useState(false);
  const [planLoading, setPlanLoading] = useState(false);
  const [agentStep, setAgentStep] = useState(0);
  const [alert, setAlert] = useState(null);
  const [form, setForm] = useState({ name: "", quantity: "", unit: "", expiryDate: "" });

  useEffect(() => { fetchIngredients(); fetchShoppingList(); fetchLatestPlan(); }, []);

  const showAlert = (msg, type = "success") => {
    setAlert({ msg, type });
    setTimeout(() => setAlert(null), 5000);
  };

  const fetchIngredients = async () => {
    try { const res = await fetch(`${API}/ingredients?userId=${USER_ID}`); setIngredients(await res.json()); } catch (e) {}
  };

  const fetchShoppingList = async () => {
    try { const res = await fetch(`${API}/ingredients/shopping-list?userId=${USER_ID}`); setShoppingList(await res.json()); } catch (e) {}
  };

  const fetchLatestPlan = async () => {
    try { const res = await fetch(`${API}/meal-plans/latest`); if (res.ok) setMealPlan(await res.json()); } catch (e) {}
  };

  const addIngredient = async () => {
    if (!form.name || !form.quantity || !form.expiryDate) { showAlert("Fill in name, quantity and expiry date", "error"); return; }
    setLoading(true);
    try {
      const res = await fetch(`${API}/ingredients?userId=${USER_ID}`, {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(form),
      });
      if (res.ok) { setForm({ name: "", quantity: "", unit: "", expiryDate: "" }); fetchIngredients(); showAlert(`${form.name} added to your fridge!`); }
    } catch (e) { showAlert("Failed to add ingredient", "error"); }
    setLoading(false);
  };

  // Marks ingredient as used up — moves to shopping list
  const markAsUsedUp = async (id, name) => {
    try {
      await fetch(`${API}/ingredients/${id}/used-up`, { method: "POST" });
      fetchIngredients();
      fetchShoppingList();
      showAlert(`${name} used up — added to your shopping list!`);
    } catch (e) { showAlert("Failed", "error"); }
  };

  const deleteIngredient = async (id) => {
    try { await fetch(`${API}/ingredients/${id}`, { method: "DELETE" }); fetchIngredients(); } catch (e) {}
  };

  // Marks shopping item as bought — removes from list
  const markAsBought = async (id, name) => {
    try {
      await fetch(`${API}/ingredients/shopping-list/${id}/bought`, { method: "POST" });
      fetchShoppingList();
      showAlert(`${name} bought — add it to your fridge!`);
    } catch (e) { showAlert("Failed", "error"); }
  };

  // const checkExpiry = async () => {
  //   try { await fetch(`${API}/ingredients/check-expiry`, { method: "POST" }); showAlert("Expiry check triggered for all students!"); }
  //   catch (e) { showAlert("Failed", "error"); }
  // };

  const generatePlan = async () => {
    if (ingredients.length === 0) { showAlert("Add some ingredients first", "error"); return; }
    if (planLoading) { showAlert("Please wait — agents are still working", "error"); return; }

    setPlanLoading(true);
    setAgentStep(0);

    // Capture previous plan's timestamp as a string for reliable comparison
    // const prevDate = mealPlan?.generatedAt ? String(mealPlan.generatedAt) : null;
    const clickedAt = new Date();
    // Animate agent steps
    const stepTimers = AGENT_STEPS.map((_, i) =>
        setTimeout(() => setAgentStep(i + 1), i * 13000)
    );

    let pollInterval = null;
    let timeoutTimer = null;

    const cleanup = () => {
      if (pollInterval) clearInterval(pollInterval);
      if (timeoutTimer) clearTimeout(timeoutTimer);
      stepTimers.forEach(t => clearTimeout(t));
      setPlanLoading(false);
      setAgentStep(0);
    };

    try {
      await fetch(`${API}/meal-plans/generate`, { method: "POST" });

      pollInterval = setInterval(async () => {
        try {
          const res = await fetch(`${API}/meal-plans/latest`);
          if (res.ok) {
            const data = await res.json();
            const planDate = new Date(
                Array.isArray(data?.generatedAt)
                    ? data.generatedAt.join('-')
                    : data?.generatedAt
            );
            if (data?.planContent && planDate > clickedAt) {
              setMealPlan(data);
              // Fix Bug 2 — refresh fridge after plan generates
              await fetchIngredients();
              await fetchShoppingList();
              cleanup();
              showAlert("Your meal plan is ready!");
            }
          }
        } catch (e) {}
      }, 4000);

      // Give up after 2 minutes
      timeoutTimer = setTimeout(() => {
        cleanup();
        showAlert("Taking longer than expected — try again", "error");
      }, 120000);

    } catch (e) {
      cleanup();
      showAlert("Failed to generate meal plan", "error");
    }
  };

  const expiringSoon = ingredients.filter(i => daysUntil(i.expiryDate) <= 2);

  return (
      <>
        <style>{styles}</style>
        <div className="app">
          <div className="header">
            <div>
              <h1>🥗 Student Meal Planner</h1>
              <p>Real-time ingredient tracking · AI-powered meal suggestions · Kafka + Claude</p>
              <span className="student-badge">👤 {USER_ID}</span>
            </div>
            <div style={{ textAlign: "right", fontSize: "0.8rem", color: "#555" }}>
              <div><span className="status-dot dot-green" />Kafka connected</div>
              <div><span className="status-dot dot-green" />Claude agents ready</div>
              <div style={{ marginTop: "0.3rem", fontSize: "0.72rem" }}>Redis: ingredients:{USER_ID}</div>
            </div>
          </div>

          {alert && <div className={`alert alert-${alert.type}`}>{alert.msg}</div>}

          {expiringSoon.length > 0 && (
              <div className="alert alert-error" style={{ marginBottom: "1.5rem" }}>
                ⚠️ <strong>{expiringSoon.map(i => i.name).join(", ")}</strong> expiring soon! Generate a meal plan to use them before they go bad.
              </div>
          )}

          <div className="grid-3" style={{ marginBottom: "1.5rem" }}>

            {/* Add Ingredient */}
            <div className="card">
              <h2>Add to Fridge</h2>
              <div className="form">
                <input placeholder="Ingredient name *" value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} onKeyDown={e => e.key === "Enter" && addIngredient()} />
                <div className="form-row">
                  <input placeholder="Quantity *" value={form.quantity} onChange={e => setForm({ ...form, quantity: e.target.value })} />
                  <input placeholder="Unit (grams...)" value={form.unit} onChange={e => setForm({ ...form, unit: e.target.value })} />
                </div>
                <input type="date" value={form.expiryDate} onChange={e => setForm({ ...form, expiryDate: e.target.value })} />
                <button className="btn btn-primary" onClick={addIngredient} disabled={loading}>
                  {loading ? "Adding..." : "Add to Fridge"}
                </button>
              </div>
            </div>

            {/* Fridge */}
            <div className="card">
              <div className="section-actions">
                <h2>My Fridge ({ingredients.length})</h2>
                {/*<button className="btn btn-outline btn-sm" onClick={checkExpiry}>Check Expiry</button>*/}
              </div>
              {ingredients.length === 0 ? (
                  <p className="empty">No ingredients yet</p>
              ) : (
                  [...ingredients].sort((a, b) => new Date(a.expiryDate) - new Date(b.expiryDate)).map(i => (
                      <div className="ingredient-item" key={i.id}>
                        <div>
                          <div className="ingredient-name">{i.name}</div>
                          <div className="ingredient-meta">{i.quantity} {i.unit} · expires {i.expiryDate}</div>
                        </div>
                        <div className="action-btns">
                          <ExpiryBadge date={i.expiryDate} />

                          <button className="icon-btn delete" onClick={() => deleteIngredient(i.id)} title="Delete">×</button>
                        </div>
                      </div>
                  ))
              )}
            </div>

            {/* Shopping List */}
            <div className="card">
              <div className="section-actions">
                <h2>
                  To Buy
                  {shoppingList.length > 0 && <span className="shopping-count">{shoppingList.length}</span>}
                </h2>
              </div>
              {shoppingList.length === 0 ? (
                  <p className="empty">Nothing to buy — mark ingredients as "Used up" to add them here</p>
              ) : (
                  shoppingList.map(item => (
                      <div className="shopping-item" key={item.id}>
                        <div>
                          <div className="shopping-item-name">{item.name}</div>
                          <div className="shopping-item-reason">
                            {item.reason === "USED_UP" ? "🍳 Used up" : "⏰ Expired"}
                            {item.unit && ` · ${item.unit}`}
                          </div>
                        </div>
                        <button className="btn btn-primary btn-sm" onClick={() => markAsBought(item.id, item.name)}>
                          ✓ Bought
                        </button>
                      </div>
                  ))
              )}
            </div>
          </div>

          {/* Meal Plan */}
          <div className="card">
            <div className="section-actions">
              <h2>AI Meal Plan</h2>
              <button className="btn btn-amber" onClick={generatePlan} disabled={planLoading}>
                {planLoading ? "Agents working..." : "Generate Weekly Plan"}
              </button>
            </div>

            {planLoading && (
                <div className="loading-agents">
                  {AGENT_STEPS.map((step, i) => (
                      <div key={i} className={`agent-step ${i < agentStep ? "active" : ""}`}>
                        <span className="agent-icon">{step.icon}</span>
                        <span>{step.label}</span>
                        {i < agentStep && <span style={{ color: "var(--sage)", marginLeft: "auto" }}>✓</span>}
                      </div>
                  ))}
                </div>
            )}

            {mealPlan && !planLoading ? (
                <MealPlanDisplay plan={mealPlan} />
            ) : !planLoading ? (
                <p className="empty">Add ingredients and click Generate Weekly Plan to get started</p>
            ) : null}
          </div>
        </div>
      </>
  );
}