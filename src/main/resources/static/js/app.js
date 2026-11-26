const TOKEN_KEY = "winery.session";

const ROLE_LABELS = {
    ROLE_ADMIN: "Администратор",
    ROLE_OPERATOR: "Оператор",
    ROLE_WAREHOUSE_KEEPER: "Домакин на склада"
};

const CATEGORY_LABELS = { WHITE: "Бяло", RED: "Черно" };

const ITEM_TYPES = {
    GRAPE: { label: "Сортове грозде", unit: "кг" },
    BOTTLE: { label: "Видове бутилки", unit: "бр." },
    BOTTLED_WINE: { label: "Бутилирани вина", unit: "бр." }
};

const VIEWS = [
    { id: "dashboard", title: "Табло", roles: null },
    { id: "warehouse", title: "Склад", roles: ["ROLE_ADMIN", "ROLE_WAREHOUSE_KEEPER"] },
    { id: "wines", title: "Вина и рецепти", roles: ["ROLE_ADMIN", "ROLE_OPERATOR"] },
    { id: "production", title: "Производство", roles: ["ROLE_ADMIN", "ROLE_OPERATOR"] },
    { id: "reports", title: "Справки", roles: null },
    { id: "notifications", title: "Известия", roles: null },
    { id: "users", title: "Потребители", roles: ["ROLE_ADMIN"] }
];

let session = loadSession();
let toastTimer = null;

const content = document.getElementById("content");

function loadSession() {
    try {
        return JSON.parse(localStorage.getItem(TOKEN_KEY));
    } catch (error) {
        return null;
    }
}

function saveSession(value) {
    session = value;
    try {
        if (value) {
            localStorage.setItem(TOKEN_KEY, JSON.stringify(value));
        } else {
            localStorage.removeItem(TOKEN_KEY);
        }
    } catch (error) {
        session = value;
    }
}

function esc(value) {
    return String(value ?? "").replace(/[&<>"']/g, (char) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
    }[char]));
}

function num(value, digits = 2) {
    return Number(value).toLocaleString("bg-BG", { maximumFractionDigits: digits });
}

function formatDate(value) {
    return new Date(value + "T00:00:00").toLocaleDateString("bg-BG");
}

function isoDate(date) {
    const offset = date.getTimezoneOffset() * 60000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
}

function hasRole(roles) {
    return !roles || roles.some((role) => session.roles.includes(role));
}

function toast(message, isError = false) {
    const element = document.getElementById("toast");
    element.textContent = message;
    element.classList.toggle("error", isError);
    element.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { element.hidden = true; }, 4500);
}

async function api(path, options = {}) {
    const headers = { "Content-Type": "application/json" };
    if (session) {
        headers.Authorization = "Bearer " + session.accessToken;
    }
    const response = await fetch(path, {
        method: options.method || "GET",
        headers,
        body: options.body ? JSON.stringify(options.body) : undefined
    });
    if (response.status === 401 && session) {
        saveSession(null);
        showLogin();
        throw new Error("Сесията изтече. Влезте отново.");
    }
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const fieldErrors = data && data.fieldErrors ? Object.values(data.fieldErrors).join(" ") : "";
        throw new Error(fieldErrors || (data && data.message) || "Възникна грешка.");
    }
    return data;
}

async function submit(action, successMessage) {
    try {
        await action();
        if (successMessage) {
            toast(successMessage);
        }
        await route();
    } catch (error) {
        toast(error.message, true);
    }
}

function formData(form) {
    return Object.fromEntries(new FormData(form).entries());
}

function showLogin() {
    document.getElementById("app-view").hidden = true;
    document.getElementById("login-view").hidden = false;
}

function showApp() {
    document.getElementById("login-view").hidden = true;
    document.getElementById("app-view").hidden = false;
    document.getElementById("user-name").textContent = session.username;
    document.getElementById("user-role").textContent = session.roles.map((role) => ROLE_LABELS[role] || role).join(", ");
    route();
}

function renderNav(activeId, alertCount) {
    document.getElementById("nav").innerHTML = VIEWS.filter((view) => hasRole(view.roles)).map((view) => {
        const count = view.id === "notifications" && alertCount > 0 ? `<span class="count">${alertCount}</span>` : "";
        return `<a href="#${view.id}" class="${view.id === activeId ? "active" : ""}">${view.title}${count}</a>`;
    }).join("");
}

async function route() {
    if (!session) {
        showLogin();
        return;
    }
    const requested = location.hash.replace("#", "") || "dashboard";
    const view = VIEWS.find((candidate) => candidate.id === requested && hasRole(candidate.roles)) || VIEWS[0];
    document.getElementById("page-title").textContent = view.title;
    try {
        const alerts = await api("/api/notifications");
        renderNav(view.id, alerts.length);
        await RENDERERS[view.id](alerts);
    } catch (error) {
        if (session) {
            content.innerHTML = `<div class="card"><p class="error">${esc(error.message)}</p></div>`;
        }
    }
}

function stockState(quantity, minimum) {
    if (Number(quantity) <= 0) {
        return { chip: "danger", label: "Липса" };
    }
    if (Number(quantity) <= Number(minimum)) {
        return { chip: "warn", label: "Критичен минимум" };
    }
    return { chip: "ok", label: "В наличност" };
}

function stockBar(quantity, minimum) {
    const state = stockState(quantity, minimum);
    const scale = Math.max(Number(minimum) * 3, Number(quantity), 1);
    const width = Math.min(100, Math.round((Number(quantity) / scale) * 100));
    const barClass = state.chip === "ok" ? "" : state.chip;
    return `<div class="bar ${barClass}"><span style="width:${width}%"></span></div>`;
}

function alertsTable(alerts) {
    if (alerts.length === 0) {
        return `<p class="muted">Няма наличности под критичния минимум.</p>`;
    }
    return `<div class="table-wrap"><table>
        <thead><tr><th>Състояние</th><th>Артикул</th><th class="num">Наличност</th><th class="num">Минимум</th></tr></thead>
        <tbody>${alerts.map((alert) => {
            const unit = ITEM_TYPES[alert.itemType].unit;
            const prefix = alert.itemType === "GRAPE" ? "Грозде " : "Бутилки ";
            const chip = alert.level === "OUT_OF_STOCK"
                ? `<span class="chip danger">Липса</span>`
                : `<span class="chip warn">Критичен минимум</span>`;
            return `<tr><td>${chip}</td><td>${esc(prefix + alert.item)}</td>
                <td class="num">${num(alert.quantity)} ${unit}</td><td class="num">${num(alert.minimum)} ${unit}</td></tr>`;
        }).join("")}</tbody></table></div>`;
}

function forecastsTable(forecasts) {
    if (forecasts.length === 0) {
        return `<p class="muted">Няма артикули с низходящ тренд или още няма достатъчно движения за прогноза.</p>`;
    }
    return `<div class="table-wrap"><table>
        <thead><tr><th>Артикул</th><th class="num">Наличност</th><th class="num">Минимум</th>
            <th class="num">Тренд на ден</th><th>Очаквана дата</th></tr></thead>
        <tbody>${forecasts.map((forecast) => {
            const unit = ITEM_TYPES[forecast.itemType].unit;
            const prefix = forecast.itemType === "GRAPE" ? "Грозде " : "Бутилки ";
            return `<tr><td>${esc(prefix + forecast.item)}</td>
                <td class="num">${num(forecast.quantity)} ${unit}</td>
                <td class="num">${num(forecast.minimum)} ${unit}</td>
                <td class="num">${num(forecast.dailyChange)} ${unit}</td>
                <td>${formatDate(forecast.expectedDate)} (след ${forecast.daysLeft} дни)</td></tr>`;
        }).join("")}</tbody></table></div>`;
}

async function renderDashboard(alerts) {
    const [grapes, bottles, wines, bottled, forecasts] = await Promise.all([
        api("/api/grapes"), api("/api/bottles"), api("/api/wines"),
        api("/api/production/bottled-wines"), api("/api/notifications/forecasts")
    ]);
    const grapeKg = grapes.reduce((sum, grape) => sum + Number(grape.quantityKg), 0);
    const emptyBottles = bottles.reduce((sum, bottle) => sum + bottle.quantity, 0);
    const bulkLiters = wines.reduce((sum, wine) => sum + Number(wine.bulkLiters), 0);
    const bottledCount = bottled.reduce((sum, stock) => sum + stock.quantity, 0);

    content.innerHTML = `
        <div class="grid">
            <div class="card kpi"><div class="muted">Грозде в склада</div><div class="value">${num(grapeKg)} кг</div></div>
            <div class="card kpi"><div class="muted">Празни бутилки</div><div class="value">${num(emptyBottles, 0)}</div></div>
            <div class="card kpi"><div class="muted">Небутилирано вино</div><div class="value">${num(bulkLiters)} л</div></div>
            <div class="card kpi"><div class="muted">Бутилирано вино</div><div class="value">${num(bottledCount, 0)} бр.</div></div>
        </div>
        <div class="columns">
            <div class="card"><h2>Известия</h2>${alertsTable(alerts)}</div>
            <div class="card"><h2>Прогноза за изчерпване</h2>${forecastsTable(forecasts)}</div>
        </div>
        <div class="card"><h2>Наличност по сортове</h2>
            ${grapes.length === 0 ? `<p class="muted">Още няма регистрирани сортове.</p>` : `<div class="table-wrap"><table>
                <thead><tr><th>Сорт</th><th>Категория</th><th class="num">Наличност, кг</th><th>Спрямо минимума</th></tr></thead>
                <tbody>${grapes.map((grape) => `<tr><td>${esc(grape.name)}</td>
                    <td><span class="chip ${grape.category === "RED" ? "red" : "white"}">${CATEGORY_LABELS[grape.category]}</span></td>
                    <td class="num">${num(grape.quantityKg)}</td>
                    <td>${stockBar(grape.quantityKg, grape.criticalMinimumKg)}</td></tr>`).join("")}</tbody></table></div>`}
        </div>`;
}

async function renderWarehouse() {
    const [grapes, bottles] = await Promise.all([api("/api/grapes"), api("/api/bottles")]);
    content.innerHTML = `
        <div class="card"><h2>Сортове грозде</h2>
            ${grapes.length === 0 ? `<p class="muted">Още няма регистрирани сортове.</p>` : `<div class="table-wrap"><table>
                <thead><tr><th>Сорт</th><th>Категория</th><th class="num">Наличност, кг</th><th>Състояние</th>
                    <th>Заприходи, кг</th><th>Добив л/кг и минимум кг</th></tr></thead>
                <tbody>${grapes.map((grape) => {
                    const state = stockState(grape.quantityKg, grape.criticalMinimumKg);
                    return `<tr><td>${esc(grape.name)}</td>
                        <td><span class="chip ${grape.category === "RED" ? "red" : "white"}">${CATEGORY_LABELS[grape.category]}</span></td>
                        <td class="num">${num(grape.quantityKg)}${stockBar(grape.quantityKg, grape.criticalMinimumKg)}</td>
                        <td><span class="chip ${state.chip}">${state.label}</span></td>
                        <td><form class="inline" data-action="grape-stock" data-id="${grape.id}">
                            <input type="number" name="quantityKg" min="0.01" step="0.01" required aria-label="кг">
                            <button class="primary" type="submit">+</button></form></td>
                        <td><form class="inline" data-action="grape-settings" data-id="${grape.id}">
                            <input type="number" name="wineYieldLitersPerKg" min="0.001" step="0.001" required value="${grape.wineYieldLitersPerKg}" aria-label="добив л/кг">
                            <input type="number" name="criticalMinimumKg" min="0" step="0.01" required value="${grape.criticalMinimumKg}" aria-label="минимум кг">
                            <button class="secondary" type="submit">Запиши</button></form></td></tr>`;
                }).join("")}</tbody></table></div>`}
        </div>
        <div class="columns">
            <div class="card"><h2>Нов сорт</h2>
                <form class="stacked" data-action="grape-create">
                    <label>Име <input type="text" name="name" required maxlength="100"></label>
                    <label>Категория <select name="category">
                        <option value="WHITE">Бяло</option><option value="RED">Черно</option></select></label>
                    <label>Добив, литри вино от 1 кг
                        <input type="number" name="wineYieldLitersPerKg" min="0.001" step="0.001" required></label>
                    <label>Критичен минимум, кг
                        <input type="number" name="criticalMinimumKg" min="0" step="0.01" value="0" required></label>
                    <label>Начално количество, кг
                        <input type="number" name="quantityKg" min="0" step="0.01" value="0" required></label>
                    <button class="primary" type="submit">Регистрирай</button>
                </form>
            </div>
            <div class="card"><h2>Бутилки</h2>
                <div class="table-wrap"><table>
                    <thead><tr><th>Обем</th><th class="num">Наличност</th><th>Състояние</th><th>Заприходи</th><th>Минимум</th></tr></thead>
                    <tbody>${bottles.map((bottle) => {
                        const state = stockState(bottle.quantity, bottle.criticalMinimum);
                        return `<tr><td>${bottle.volumeMl} ml</td><td class="num">${num(bottle.quantity, 0)}</td>
                            <td><span class="chip ${state.chip}">${state.label}</span></td>
                            <td><form class="inline" data-action="bottle-stock" data-id="${bottle.id}">
                                <input type="number" name="quantity" min="1" step="1" required aria-label="брой">
                                <button class="primary" type="submit">+</button></form></td>
                            <td><form class="inline" data-action="bottle-minimum" data-id="${bottle.id}">
                                <input type="number" name="criticalMinimum" min="0" step="1" required value="${bottle.criticalMinimum}" aria-label="минимум">
                                <button class="secondary" type="submit">Запиши</button></form></td></tr>`;
                    }).join("")}</tbody></table></div>
            </div>
        </div>`;
}

function recipeRow(grapes) {
    return `<div class="recipe-row">
        <select name="grapeVarietyId" required aria-label="сорт">${grapes.map((grape) =>
            `<option value="${grape.id}">${esc(grape.name)} (${CATEGORY_LABELS[grape.category]})</option>`).join("")}</select>
        <input type="number" name="quantityKg" min="0.01" step="0.01" required placeholder="кг" aria-label="кг за партида">
        <button type="button" data-remove-row aria-label="премахни">×</button></div>`;
}

async function renderWines() {
    const [wines, grapes] = await Promise.all([api("/api/wines"), api("/api/grapes")]);
    content.innerHTML = `
        <div class="card"><h2>Типове вино</h2>
            ${wines.length === 0 ? `<p class="muted">Още няма създадени вина.</p>` : `<div class="table-wrap"><table>
                <thead><tr><th>Вино</th><th>Рецепта за една партида</th><th class="num">Литри от партида</th><th class="num">Небутилирано, л</th></tr></thead>
                <tbody>${wines.map((wine) => `<tr><td>${esc(wine.name)}</td>
                    <td>${wine.recipe.map((item) => `<div>${esc(item.grapeVarietyName)}: ${num(item.quantityKg)} кг</div>`).join("")}</td>
                    <td class="num">${num(wine.litersPerBatch)}</td><td class="num">${num(wine.bulkLiters)}</td></tr>`).join("")}</tbody></table></div>`}
        </div>
        <div class="card"><h2>Ново вино</h2>
            ${grapes.length === 0 ? `<p class="muted">Първо трябва да има регистрирани сортове грозде в склада.</p>` : `
            <form class="stacked" data-action="wine-create">
                <label>Име <input type="text" name="name" required maxlength="100"></label>
                <div class="muted">Сортове и килограми за една партида</div>
                <div id="recipe-rows">${recipeRow(grapes)}</div>
                <button class="secondary" type="button" id="add-recipe-row">Добави сорт</button>
                <button class="primary" type="submit">Създай</button>
            </form>`}
        </div>`;
    const addButton = document.getElementById("add-recipe-row");
    if (addButton) {
        addButton.addEventListener("click", () => {
            document.getElementById("recipe-rows").insertAdjacentHTML("beforeend", recipeRow(grapes));
        });
    }
}

function wineOptions(wines, withBulk) {
    return wines.map((wine) => {
        const detail = withBulk ? `небутилирано: ${num(wine.bulkLiters)} л` : `${num(wine.litersPerBatch)} л от партида`;
        return `<option value="${wine.id}">${esc(wine.name)} (${detail})</option>`;
    }).join("");
}

async function renderProduction() {
    const [wines, bottled] = await Promise.all([api("/api/wines"), api("/api/production/bottled-wines")]);
    const forms = wines.length === 0 ? `<div class="card"><p class="muted">Първо създайте тип вино с рецепта.</p></div>` : `
        <div class="columns">
            <div class="card"><h2>Производство</h2>
                <form class="stacked" data-action="produce">
                    <label>Вино <select name="wineTypeId">${wineOptions(wines, false)}</select></label>
                    <label>Брой партиди <input type="number" name="batches" min="1" step="1" value="1" required></label>
                    <button class="primary" type="submit">Произведи</button>
                </form>
            </div>
            <div class="card"><h2>Бутилиране</h2>
                <form class="stacked" data-action="suggest">
                    <label>Вино <select name="wineTypeId">${wineOptions(wines, true)}</select></label>
                    <label>Литри за бутилиране <input type="number" name="liters" min="0.001" step="0.001" required></label>
                    <button class="primary" type="submit">Изчисли оптимално запълване</button>
                </form>
                <div id="plan"></div>
            </div>
        </div>`;
    content.innerHTML = `${forms}
        <div class="card"><h2>Бутилирани вина</h2>
            ${bottled.length === 0 ? `<p class="muted">Още няма бутилирано вино.</p>` : `<div class="table-wrap"><table>
                <thead><tr><th>Вино</th><th>Бутилка</th><th class="num">Наличност, бр.</th></tr></thead>
                <tbody>${bottled.map((stock) => `<tr><td>${esc(stock.wineTypeName)}</td>
                    <td>${stock.bottleTypeVolumeMl} ml</td><td class="num">${num(stock.quantity, 0)}</td></tr>`).join("")}</tbody></table></div>`}
        </div>`;
}

function renderPlan(plan) {
    document.getElementById("plan").innerHTML = `
        <h3 style="margin-top:20px">Предложено разпределение</h3>
        <div class="summary">
            <div><div class="muted">Ще се бутилират</div><strong>${num(plan.filledMl, 0)} ml</strong></div>
            <div><div class="muted">Остават небутилирани</div><strong>${num(plan.leftoverMl, 0)} ml</strong></div>
        </div>
        <form data-action="bottle" data-wine="${plan.wineTypeId}">
            <div class="plan">${plan.bottles.map((bottle) => `<label>${bottle.volumeMl} ml
                <input type="number" name="${bottle.bottleTypeId}" min="0" step="1" value="${bottle.count}" required></label>`).join("")}</div>
            <p class="muted">Можете да коригирате броя преди потвърждение.</p>
            <button class="primary" type="submit">Бутилирай</button>
        </form>`;
}

async function renderReports() {
    const today = new Date();
    const monthAgo = new Date(today.getTime() - 30 * 24 * 60 * 60 * 1000);
    content.innerHTML = `
        <div class="card">
            <form class="row" data-action="report">
                <label>Справка <select name="type">${Object.entries(ITEM_TYPES).map(([value, type]) =>
                    `<option value="${value}">${type.label}</option>`).join("")}</select></label>
                <label>От <input type="date" name="from" value="${isoDate(monthAgo)}" required></label>
                <label>До <input type="date" name="to" value="${isoDate(today)}" required></label>
                <button class="primary" type="submit">Покажи</button>
            </form>
        </div>
        <div id="report"></div>`;
    await loadReport(content.querySelector("form"));
}

async function loadReport(form) {
    const filter = formData(form);
    const rows = await api("/api/reports?" + new URLSearchParams(filter).toString());
    const type = ITEM_TYPES[filter.type];
    document.getElementById("report").innerHTML = `<div class="card"><h2>${type.label}, ${formatDate(filter.from)} – ${formatDate(filter.to)}</h2>
        ${rows.length === 0 ? `<p class="muted">Няма движения до края на избрания период.</p>` : `<div class="table-wrap"><table>
            <thead><tr><th>Артикул</th><th class="num">Начална наличност, ${type.unit}</th><th class="num">Постъпили</th>
                <th class="num">Изразходвани</th><th class="num">Крайна наличност, ${type.unit}</th></tr></thead>
            <tbody>${rows.map((row) => `<tr><td>${esc(row.item)}</td><td class="num">${num(row.opening)}</td>
                <td class="num">${num(row.received)}</td><td class="num">${num(row.consumed)}</td>
                <td class="num">${num(row.closing)}</td></tr>`).join("")}</tbody></table></div>`}</div>`;
}

async function renderNotifications(alerts) {
    const forecasts = await api("/api/notifications/forecasts");
    content.innerHTML = `
        <div class="card"><h2>Липса и критичен минимум</h2>${alertsTable(alerts)}</div>
        <div class="card"><h2>Прогноза за изчерпване</h2>
            <p class="muted">Изчислява се с линейна регресия върху наличностите от последните 60 дни и показва кога
                артикулът се очаква да достигне критичния си минимум при същия темп на разход.</p>
            ${forecastsTable(forecasts)}</div>`;
}

async function renderUsers() {
    const users = await api("/api/admin/users");
    content.innerHTML = `
        <div class="card"><h2>Потребители</h2>
            <div class="table-wrap"><table>
                <thead><tr><th>Име</th><th>Потребителско име</th><th>Имейл</th><th>Роля</th></tr></thead>
                <tbody>${users.map((user) => `<tr><td>${esc(user.name)}</td><td>${esc(user.username)}</td>
                    <td>${esc(user.email)}</td>
                    <td>${user.roleNames.map((role) => `<span class="chip">${ROLE_LABELS[role] || esc(role)}</span>`).join(" ")}</td></tr>`).join("")}</tbody></table></div>
        </div>
        <div class="card"><h2>Нов потребител</h2>
            <form class="stacked" data-action="user-create">
                <label>Име <input type="text" name="name" required maxlength="100"></label>
                <label>Потребителско име <input type="text" name="username" required minlength="3" maxlength="50"></label>
                <label>Имейл <input type="email" name="email" required></label>
                <label>Парола <input type="password" name="password" required minlength="6" maxlength="72" autocomplete="new-password"></label>
                <label>Роля <select name="role">
                    <option value="OPERATOR">Оператор (винопроизводител)</option>
                    <option value="WAREHOUSE_KEEPER">Домакин на склада</option></select></label>
                <button class="primary" type="submit">Създай</button>
            </form>
        </div>`;
}

const RENDERERS = {
    dashboard: renderDashboard,
    warehouse: renderWarehouse,
    wines: renderWines,
    production: renderProduction,
    reports: renderReports,
    notifications: renderNotifications,
    users: renderUsers
};

const ACTIONS = {
    "grape-create": (form) => submit(() => api("/api/grapes", { method: "POST", body: formData(form) }),
        "Сортът е регистриран."),
    "grape-stock": (form) => submit(() => api(`/api/grapes/${form.dataset.id}/stock`,
        { method: "POST", body: formData(form) }), "Количеството е заприходено."),
    "grape-settings": (form) => submit(() => api(`/api/grapes/${form.dataset.id}`,
        { method: "PUT", body: formData(form) }), "Настройките са записани."),
    "bottle-stock": (form) => submit(() => api(`/api/bottles/${form.dataset.id}/stock`,
        { method: "POST", body: formData(form) }), "Бутилките са заприходени."),
    "bottle-minimum": (form) => submit(() => api(`/api/bottles/${form.dataset.id}/minimum`,
        { method: "PUT", body: formData(form) }), "Критичният минимум е записан."),
    "wine-create": (form) => {
        const recipe = Array.from(form.querySelectorAll(".recipe-row")).map((row) => ({
            grapeVarietyId: Number(row.querySelector("select").value),
            quantityKg: row.querySelector("input").value
        }));
        return submit(() => api("/api/wines", { method: "POST", body: { name: form.elements.name.value, recipe } }),
            "Виното е създадено.");
    },
    "produce": (form) => submit(async () => {
        const result = await api("/api/production/batches", { method: "POST", body: formData(form) });
        toast(`Произведени са ${num(result.litersProduced)} л от ${result.wineTypeName}.`);
    }),
    "suggest": async (form) => {
        try {
            renderPlan(await api("/api/production/bottling/suggestion", { method: "POST", body: formData(form) }));
        } catch (error) {
            toast(error.message, true);
        }
    },
    "bottle": (form) => {
        const bottles = Array.from(form.querySelectorAll("input")).map((input) => ({
            bottleTypeId: Number(input.name),
            count: Number(input.value)
        }));
        return submit(() => api("/api/production/bottling",
            { method: "POST", body: { wineTypeId: Number(form.dataset.wine), bottles } }), "Виното е бутилирано.");
    },
    "report": async (form) => {
        try {
            await loadReport(form);
        } catch (error) {
            toast(error.message, true);
        }
    },
    "user-create": (form) => submit(() => api("/api/admin/users", { method: "POST", body: formData(form) }),
        "Потребителят е създаден.")
};

content.addEventListener("submit", (event) => {
    const action = ACTIONS[event.target.dataset.action];
    if (action) {
        event.preventDefault();
        action(event.target);
    }
});

content.addEventListener("click", (event) => {
    if (event.target.matches("[data-remove-row]")) {
        const rows = document.querySelectorAll("#recipe-rows .recipe-row");
        if (rows.length > 1) {
            event.target.closest(".recipe-row").remove();
        }
    }
});

document.getElementById("login-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const errorElement = document.getElementById("login-error");
    errorElement.hidden = true;
    try {
        saveSession(await api("/api/auth/login", { method: "POST", body: formData(event.target) }));
        event.target.reset();
        location.hash = "#dashboard";
        showApp();
    } catch (error) {
        errorElement.textContent = "Грешно потребителско име или парола.";
        errorElement.hidden = false;
    }
});

document.getElementById("logout").addEventListener("click", () => {
    saveSession(null);
    showLogin();
});

window.addEventListener("hashchange", route);

if (session) {
    showApp();
} else {
    showLogin();
}
