const SESSION_KEY = "winery.session";

const ROLE_LABELS = {
    ROLE_ADMIN: "Администратор",
    ROLE_OPERATOR: "Оператор",
    ROLE_WAREHOUSE_KEEPER: "Домакин на склада"
};

const ROLE_CHIPS = { ROLE_ADMIN: "gold", ROLE_OPERATOR: "primary", ROLE_WAREHOUSE_KEEPER: "neutral" };

const CATEGORY = {
    RED: { label: "Червено", chip: "red", plural: "Червени", lower: "червено" },
    WHITE: { label: "Бяло", chip: "white", plural: "Бели", lower: "бяло" }
};

const ITEM_TYPES = {
    GRAPE: { label: "Сортове грозде", unit: "кг" },
    BOTTLE: { label: "Празни бутилки", unit: "бр." },
    BOTTLED_WINE: { label: "Бутилирани вина", unit: "бр." }
};

const RECIPE_COLORS = ["#6b1d2a", "#b08d57", "#c98b95", "#8a6f2c", "#766d69", "#3e0f18"];

const BOTTLE_SIZES = { 750: [40, 111], 375: [32, 94], 200: [25, 74], 187: [24, 70] };

const EDITORS = ["ROLE_ADMIN", "ROLE_OPERATOR"];
const KEEPERS = ["ROLE_ADMIN", "ROLE_WAREHOUSE_KEEPER"];

const VIEWS = [
    { id: "dashboard", title: "Табло", icon: "dashboard", roles: null },
    { id: "warehouse", title: "Склад", icon: "warehouse", roles: KEEPERS },
    { id: "wines", title: "Вина и рецепти", icon: "wine", roles: EDITORS },
    { id: "production", title: "Производство", icon: "flask", roles: EDITORS },
    { id: "reports", title: "Справки", icon: "chart", roles: null },
    { id: "notifications", title: "Известия", icon: "bell", roles: null },
    { id: "users", title: "Потребители", icon: "users", roles: ["ROLE_ADMIN"] }
];

const content = document.getElementById("content");
let session = loadSession();
let refreshTimer = null;
let currentView = null;

function storageFor(remember) {
    return remember ? localStorage : sessionStorage;
}

function loadSession() {
    for (const storage of [localStorage, sessionStorage]) {
        try {
            const value = JSON.parse(storage.getItem(SESSION_KEY));
            if (value && value.accessToken) {
                return value;
            }
        } catch (error) {
            continue;
        }
    }
    return null;
}

function saveSession(value, remember) {
    session = value;
    for (const storage of [localStorage, sessionStorage]) {
        try {
            storage.removeItem(SESSION_KEY);
        } catch (error) {
            continue;
        }
    }
    if (value) {
        try {
            storageFor(remember).setItem(SESSION_KEY, JSON.stringify(value));
        } catch (error) {
            session = value;
        }
    }
}

function esc(value) {
    return String(value ?? "").replace(/[&<>"']/g, (char) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"
    }[char]));
}

function icon(name, size) {
    const dimensions = size ? `width:${size}px;height:${size}px;` : "";
    return `<span class="i" style="--icon:url(/img/icons/${name}.svg);${dimensions}" aria-hidden="true"></span>`;
}

function chip(label, tone) {
    return `<span class="chip chip-${tone}">${esc(label)}</span>`;
}

function num(value, maxDigits = 2, minDigits = 0) {
    return Number(value || 0).toLocaleString("bg-BG", {
        maximumFractionDigits: maxDigits,
        minimumFractionDigits: minDigits,
        useGrouping: "always"
    });
}

function ml(text) {
    return String(text).replace(/ ml\b/g, " мл");
}

function plural(count, one, many) {
    return Number(count) === 1 ? one : many;
}

function isoDate(date) {
    const offset = date.getTimezoneOffset() * 60000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 10);
}

function formatDate(value) {
    return new Date(value + "T00:00:00").toLocaleDateString("bg-BG", {
        day: "2-digit", month: "2-digit", year: "numeric"
    }).replace(/\s?г\.?$/, "");
}

function todayLabel() {
    const text = new Date().toLocaleDateString("bg-BG", {
        weekday: "long", day: "numeric", month: "long", year: "numeric"
    }).replace(/\s?г\.?$/, "");
    return text.charAt(0).toUpperCase() + text.slice(1);
}

function greeting() {
    const hour = new Date().getHours();
    if (hour < 11) {
        return "Добро утро";
    }
    return hour < 18 ? "Добър ден" : "Добър вечер";
}

function initials(name) {
    return String(name || "").split(/\s+/).filter(Boolean).slice(0, 2)
        .map((part) => part.charAt(0).toUpperCase()).join("") || "?";
}

function hasRole(roles) {
    return !roles || roles.some((role) => session.roles.includes(role));
}

function datePill() {
    return `<span class="pill">${icon("calendar")}${esc(todayLabel())}</span>`;
}

function pageHeader(title, subtitle, actions = "") {
    return `<header class="page-header">
        <div class="heading"><h1 class="display">${esc(title)}</h1><p class="muted">${esc(subtitle)}</p></div>
        <div class="header-actions">${actions}</div>
    </header>`;
}

function cardHeader(title, description, extra = "") {
    return `<div class="card-header">
        <div class="heading"><h2 class="section-title">${esc(title)}</h2>${description ? `<p class="desc">${esc(description)}</p>` : ""}</div>
        ${extra}
    </div>`;
}

function emptyState(iconName, text) {
    return `<div class="empty"><span class="icon-circle">${icon(iconName)}</span><p>${esc(text)}</p></div>`;
}

function stockStatus(quantity, minimum) {
    if (Number(quantity) <= 0) {
        return { tone: "danger", label: "Липса" };
    }
    if (Number(quantity) <= Number(minimum)) {
        return { tone: "warning", label: "Критичен минимум" };
    }
    return { tone: "success", label: "В наличност" };
}

function stockBar(quantity, minimum, scale) {
    const status = stockStatus(quantity, minimum);
    const fill = Math.min(100, (Number(quantity) / scale) * 100);
    const marker = Math.min(99, (Number(minimum) / scale) * 100);
    const tone = status.tone === "success" ? "" : status.tone;
    return `<div class="bar"><span class="fill ${tone}" style="width:${fill}%"></span><span class="min" style="left:${marker}%"></span></div>`;
}

function stockScale(items, quantityOf, minimumOf, factor = 1.08) {
    const largest = items.reduce((max, item) => Math.max(max, Number(quantityOf(item)), Number(minimumOf(item))), 0);
    return largest * factor || 1;
}

function field({ name, label, type = "text", value = "", suffix = "", options = null, attrs = "", helper = "", className = "" }) {
    let input;
    if (options) {
        input = `<select name="${name}" ${attrs}>${options}</select>${icon("chevron-down").replace("class=\"i\"", "class=\"i chevron\"")}`;
    } else {
        input = `<input type="${type}" name="${name}" value="${esc(value)}" ${attrs}>${suffix ? `<span class="suffix">${esc(suffix)}</span>` : ""}`;
    }
    return `<label class="field ${className}" data-field="${name}">
        ${label ? `<span class="field-label">${esc(label)}</span>` : ""}
        <span class="control">${input}<span class="i err-icon" style="--icon:url(/img/icons/alert-circle.svg)"></span></span>
        <span class="helper" data-default="${esc(helper)}">${esc(helper)}</span>
    </label>`;
}

function clearFieldErrors(form) {
    form.querySelectorAll(".field.has-error").forEach((element) => {
        element.classList.remove("has-error");
        const helper = element.querySelector(".helper");
        helper.textContent = helper.dataset.default || "";
    });
}

function setFieldError(form, name, message) {
    const element = form.querySelector(`.field[data-field="${name}"]`);
    if (!element) {
        return false;
    }
    element.classList.add("has-error");
    element.querySelector(".helper").textContent = message;
    return true;
}

function toast(type, title, message) {
    const icons = { success: "check-circle", error: "alert-circle", warning: "alert-triangle" };
    const element = document.createElement("div");
    element.className = `toast toast-${type}`;
    element.setAttribute("role", type === "error" ? "alert" : "status");
    element.innerHTML = `<span class="icon-wrap">${icon(icons[type])}</span>
        <div class="text"><p class="strong">${esc(title)}</p><p>${esc(message)}</p></div>
        <button class="close" type="button" aria-label="Затвори">${icon("x")}</button>`;
    element.querySelector(".close").addEventListener("click", () => element.remove());
    document.getElementById("toasts").appendChild(element);
    setTimeout(() => element.remove(), 5000);
}

function success(message) {
    toast("success", "Успешно записано", message);
}

function failure(error) {
    toast("error", "Действието не е изпълнено", error.message);
}

class ApiError extends Error {
    constructor(message, status, fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors || {};
    }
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
        throw new ApiError("Сесията изтече. Влезте отново.", 401);
    }
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const fieldErrors = data && data.fieldErrors ? data.fieldErrors : {};
        const message = Object.values(fieldErrors).join(" ") || (data && data.message) || "Възникна грешка.";
        throw new ApiError(message, response.status, fieldErrors);
    }
    return data;
}

function formData(form) {
    return Object.fromEntries(new FormData(form).entries());
}

function downloadCsv(filename, rows) {
    const csv = rows.map((row) => row.map((cell) => {
        const value = String(cell ?? "");
        return /[;"\n]/.test(value) ? `"${value.replace(/"/g, "\"\"")}"` : value;
    }).join(";")).join("\r\n");
    const blob = new Blob(["﻿" + csv], { type: "text/csv;charset=utf-8" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

function wineCategory(wine, grapesById) {
    const allWhite = wine.recipe.length > 0 && wine.recipe.every((item) => {
        const grape = grapesById.get(item.grapeVarietyId);
        return grape && grape.category === "WHITE";
    });
    return allWhite ? "WHITE" : "RED";
}

function bottleImage(volumeMl) {
    const [width, height] = BOTTLE_SIZES[volumeMl] || [32, 94];
    return `<img src="/img/bottles/bottle-${volumeMl}.svg" width="${width}" height="${height}" alt="Бутилка ${volumeMl} мл">`;
}

function showLogin() {
    stopRefresh();
    document.getElementById("app-view").hidden = true;
    document.getElementById("login-view").hidden = false;
    document.querySelector("#login-form input[name=username]").focus();
}

function showApp() {
    document.getElementById("login-view").hidden = true;
    document.getElementById("app-view").hidden = false;
    const name = session.name || session.username;
    document.getElementById("user-name").textContent = name;
    document.getElementById("user-initials").textContent = initials(name);
    document.getElementById("user-role").textContent = session.roles.map((role) => ROLE_LABELS[role] || role).join(", ");
    document.getElementById("season-title").textContent = "Реколта " + new Date().getFullYear();
    route();
}

function renderNav(activeId, alertCount) {
    document.getElementById("nav-items").innerHTML = VIEWS.filter((view) => hasRole(view.roles)).map((view) => {
        const badge = view.id === "notifications" && alertCount > 0 ? `<span class="badge">${alertCount}</span>` : "";
        const current = view.id === activeId ? " aria-current=\"page\"" : "";
        return `<a href="#${view.id}" class="nav-item ${view.id === activeId ? "active" : ""}"${current}>${icon(view.icon)}<span class="label">${esc(view.title)}</span>${badge}</a>`;
    }).join("");
}

function stopRefresh() {
    clearInterval(refreshTimer);
    refreshTimer = null;
}

async function route() {
    if (!session) {
        showLogin();
        return;
    }
    stopRefresh();
    const requested = location.hash.replace("#", "") || "dashboard";
    const view = VIEWS.find((candidate) => candidate.id === requested && hasRole(candidate.roles)) || VIEWS[0];
    const changedView = currentView !== view.id;
    currentView = view.id;
    document.title = `${view.title} · Winery`;
    try {
        const alerts = await api("/api/notifications");
        renderNav(view.id, alerts.length);
        await RENDERERS[view.id](alerts);
        if (changedView) {
            window.scrollTo(0, 0);
        }
    } catch (error) {
        if (session) {
            content.innerHTML = `<div class="card">${emptyState("alert-circle", error.message)}</div>`;
        }
    }
}

function alertRow(alert, grapesByName) {
    const danger = alert.level === "OUT_OF_STOCK";
    const unit = ITEM_TYPES[alert.itemType].unit;
    let title = ml(alert.item);
    let subtitle = "Празни бутилки";
    if (alert.itemType === "GRAPE") {
        const grape = grapesByName.get(alert.item);
        subtitle = grape ? `Сорт грозде, ${CATEGORY[grape.category].lower}` : "Сорт грозде";
    } else {
        title = "Бутилки " + title;
    }
    return `<div class="list-row">
        <span class="alert-icon ${danger ? "danger" : "warning"}">${icon(danger ? "alert-circle" : "alert-triangle")}</span>
        <div class="stack grow"><span class="strong">${esc(title)}</span><span class="caption muted">${esc(subtitle)}</span></div>
        <div class="stack stack-end"><span class="strong ${danger ? "danger-text" : "warning-text"}">${num(alert.quantity)} ${unit}</span>
            <span class="caption subtle">мин. ${num(alert.minimum)} ${unit}</span></div>
        <div class="chip-slot">${chip(danger ? "Липса" : "Критичен минимум", danger ? "danger" : "warning")}</div>
    </div>`;
}

function alertsCard(alerts, grapes, limit) {
    const grapesByName = new Map(grapes.map((grape) => [grape.name, grape]));
    const shown = limit ? alerts.slice(0, limit) : alerts;
    const badge = alerts.length > 0 ? chip(`${alerts.length} ${plural(alerts.length, "активен", "активни")}`, "danger") : chip("Няма", "success");
    const body = alerts.length === 0
        ? emptyState("check-circle", "Всички наличности са над критичния минимум.")
        : shown.map((alert) => alertRow(alert, grapesByName)).join("");
    const link = limit && alerts.length > 0
        ? `<a class="card-link" href="#notifications">Към всички известия ${icon("arrow-up-right")}</a>` : "";
    return `<section class="card card-tight">
        ${cardHeader("Сигнали за наличност", "Позиции без наличност или на критичен минимум", badge)}
        <div>${body}</div>${link}
    </section>`;
}

function forecastRow(forecast) {
    const unit = ITEM_TYPES[forecast.itemType].unit;
    const title = forecast.itemType === "GRAPE" ? forecast.item : "Бутилки " + ml(forecast.item);
    const tone = forecast.daysLeft <= 14 ? "danger" : forecast.daysLeft <= 21 ? "warning" : "";
    const width = Math.max(4, Math.min(100, (forecast.daysLeft / 60) * 100));
    return `<div class="list-row">
        <div class="stack grow"><span class="strong">${esc(title)}</span>
            <span class="caption muted">${num(forecast.quantity)} / ${num(forecast.minimum)} ${unit}, ${num(forecast.dailyChange, 1).replace("-", "−")} ${unit}/ден</span></div>
        <div class="forecast-days">
            <span class="value"><span class="number">${num(forecast.daysLeft, 0)}</span><span class="caption muted">${plural(forecast.daysLeft, "ден", "дни")}</span></span>
            <div class="bar" style="width:120px"><span class="fill ${tone}" style="width:${width}%"></span></div>
        </div>
        <span class="forecast-date">${formatDate(forecast.expectedDate)}</span>
    </div>`;
}

function forecastCard(forecasts, limit, note) {
    const shown = limit ? forecasts.slice(0, limit) : forecasts;
    const body = forecasts.length === 0
        ? emptyState("trending-down", "Няма позиции с низходящ тренд или още няма достатъчно движения за прогноза.")
        : shown.map(forecastRow).join("");
    return `<section class="card card-tight">
        ${cardHeader("Прогноза за изчерпване", "Очаквана дата, на която позицията достига критичния минимум", chip("по текущ темп", "gold"))}
        <div>${body}</div>
        ${note ? `<p class="caption subtle" style="padding-top:8px">${esc(note)}</p>` : ""}
    </section>`;
}

async function renderDashboard(alerts) {
    const today = new Date();
    const weekAgo = new Date(today.getTime() - 6 * 24 * 60 * 60 * 1000);
    const [grapes, bottles, wines, bottled, forecasts, weekly] = await Promise.all([
        api("/api/grapes"), api("/api/bottles"), api("/api/wines"),
        api("/api/production/bottled-wines"), api("/api/notifications/forecasts"),
        api(`/api/reports?type=BOTTLED_WINE&from=${isoDate(weekAgo)}&to=${isoDate(today)}`)
    ]);
    const grapeKg = grapes.reduce((sum, grape) => sum + Number(grape.quantityKg), 0);
    const lowGrapes = grapes.filter((grape) => Number(grape.quantityKg) <= Number(grape.criticalMinimumKg)).length;
    const emptyBottles = bottles.reduce((sum, bottle) => sum + bottle.quantity, 0);
    const missingSizes = bottles.filter((bottle) => bottle.quantity <= 0).length;
    const lowSizes = bottles.filter((bottle) => bottle.quantity > 0 && bottle.quantity <= bottle.criticalMinimum).length;
    const bulkLiters = wines.reduce((sum, wine) => sum + Number(wine.bulkLiters), 0);
    const winesInTanks = wines.filter((wine) => Number(wine.bulkLiters) > 0).length;
    const bottledCount = bottled.reduce((sum, stock) => sum + stock.quantity, 0);
    const bottledThisWeek = weekly.reduce((sum, row) => sum + Number(row.received), 0);

    const bottleNote = missingSizes > 0
        ? `<span class="dot dot-danger"></span>${bottles.length} размера, ${missingSizes} ${plural(missingSizes, "размер липсва", "размера липсват")}`
        : lowSizes > 0
            ? `<span class="dot dot-warning"></span>${bottles.length} размера, ${lowSizes} на критичен минимум`
            : `<span class="dot dot-success"></span>Всички ${bottles.length} размера са налични`;
    const firstName = String(session.name || session.username).split(/\s+/)[0];
    const canProduce = hasRole(EDITORS);
    const canStock = hasRole(KEEPERS);
    const scale = stockScale(grapes, (grape) => grape.quantityKg, (grape) => grape.criticalMinimumKg);

    content.innerHTML = `
        ${pageHeader(`${greeting()}, ${firstName}`, "Преглед на склада и производството към днес.",
            `${datePill()}<span class="pill" title="Таблото се опреснява всяка минута">На живо <span class="dot dot-lg dot-success"></span></span>
            ${canProduce ? `<a class="btn btn-primary" href="#production">${icon("plus")}Ново производство</a>` : ""}`)}
        <div class="kpis">
            <div class="kpi kpi-accent">
                <div class="kpi-top"><span class="icon-circle">${icon("grape")}</span>
                    <span class="kpi-value"><span class="display">${num(grapeKg, 0)}</span><span class="kpi-unit">кг</span></span></div>
                <div class="kpi-meta"><span class="label">Грозде на склад</span>
                    <span class="caption muted">${grapes.length} ${plural(grapes.length, "сорт", "сорта")}, ${lowGrapes} под минимума</span></div>
            </div>
            <div class="kpi">
                <div class="kpi-top"><span class="icon-circle">${icon("bottle")}</span>
                    <span class="kpi-value"><span class="display">${num(emptyBottles, 0)}</span><span class="kpi-unit">бр.</span></span></div>
                <div class="kpi-meta"><span class="label">Празни бутилки</span><span class="kpi-note caption muted">${bottleNote}</span></div>
            </div>
            <div class="kpi">
                <div class="kpi-top"><span class="icon-circle">${icon("droplet")}</span>
                    <span class="kpi-value"><span class="display">${num(bulkLiters, 1)}</span><span class="kpi-unit">л</span></span></div>
                <div class="kpi-meta"><span class="label">Небутилирано вино</span>
                    <span class="caption muted">${winesInTanks} ${plural(winesInTanks, "вид вино", "вида вино")} в цистерни</span></div>
            </div>
            <div class="kpi">
                <div class="kpi-top"><span class="icon-circle">${icon("wine")}</span>
                    <span class="kpi-value"><span class="display">${num(bottledCount, 0)}</span><span class="kpi-unit">бут.</span></span></div>
                <div class="kpi-meta"><span class="label">Бутилирано вино</span>
                    <span class="kpi-note caption muted"><span class="dot dot-success"></span>+ ${num(bottledThisWeek, 0)} ${plural(bottledThisWeek, "бутилка", "бутилки")} тази седмица</span></div>
            </div>
        </div>
        <div class="row-2">
            ${alertsCard(alerts, grapes, 5)}
            ${forecastCard(forecasts, 5)}
        </div>
        <section class="card">
            ${cardHeader("Наличност грозде по сортове", "Чертата върху лентата отбелязва критичния минимум",
                canStock ? `<a class="btn btn-secondary btn-sm" href="#warehouse">${icon("warehouse")}Към склада</a>` : "")}
            ${grapes.length === 0 ? emptyState("grape", "Още няма регистрирани сортове грозде.") : `<div class="table-wrap"><table class="table">
                <thead><tr><th>Сорт</th><th>Категория</th><th>Наличност</th><th class="num">Мин.</th><th class="num">Статус</th></tr></thead>
                <tbody>${grapes.map((grape) => {
                    const status = stockStatus(grape.quantityKg, grape.criticalMinimumKg);
                    return `<tr><td class="name">${esc(grape.name)}</td>
                        <td>${chip(CATEGORY[grape.category].label, CATEGORY[grape.category].chip)}</td>
                        <td><div class="stock-cell">${stockBar(grape.quantityKg, grape.criticalMinimumKg, scale)}<span class="strong">${num(grape.quantityKg)} кг</span></div></td>
                        <td class="num muted">${num(grape.criticalMinimumKg)} кг</td>
                        <td class="num">${chip(status.label, status.tone)}</td></tr>`;
                }).join("")}</tbody></table></div>`}
        </section>`;

    refreshTimer = setInterval(() => {
        if (document.visibilityState === "visible" && currentView === "dashboard" && !content.contains(document.activeElement)) {
            route();
        }
    }, 60000);
}

function inlineEditButton(kind, id, value, display) {
    return `<button type="button" class="inline-edit" data-edit="${kind}" data-id="${id}" data-value="${esc(value)}" title="Редактирай">
        <span class="value">${esc(display)}</span>${icon("pencil")}</button>`;
}

function addStockForm(action, id, name, unit, step, full) {
    return `<form class="add-stock ${full ? "add-stock-full" : ""}" data-action="${action}" data-id="${id}">
        <label class="mini-input"><input type="number" name="${name}" min="${step}" step="${step}" placeholder="0" required aria-label="Количество">
            <span>${unit}</span></label>
        <button class="square-btn" type="submit" title="Заприходи" aria-label="Заприходи">${icon("plus")}</button>
    </form>`;
}

async function renderWarehouse() {
    const [grapes, bottles] = await Promise.all([api("/api/grapes"), api("/api/bottles")]);
    const totalKg = grapes.reduce((sum, grape) => sum + Number(grape.quantityKg), 0);
    const missingGrapes = grapes.filter((grape) => Number(grape.quantityKg) <= 0).length;
    const lowGrapes = grapes.filter((grape) => Number(grape.quantityKg) > 0 && Number(grape.quantityKg) <= Number(grape.criticalMinimumKg)).length;
    const missingBottles = bottles.filter((bottle) => bottle.quantity <= 0).length;
    const scale = stockScale(grapes, (grape) => grape.quantityKg, (grape) => grape.criticalMinimumKg);

    content.innerHTML = `
        ${pageHeader("Склад", "Наличности на грозде и празни бутилки. Стойностите в сивите полета се редактират на място.",
            `${datePill()}<button class="btn btn-secondary" type="button" id="export-warehouse">${icon("download")}Експорт</button>
            <button class="btn btn-primary" type="button" data-focus="grape-name">${icon("plus")}Нов сорт</button>`)}
        <div class="segmented segmented-lg align-start" role="tablist">
            <button type="button" class="active" data-scroll="grapes-section">Сортове грозде, ${grapes.length}</button>
            <button type="button" data-scroll="bottles-section">Бутилки, ${bottles.length}</button>
        </div>
        <section class="card" id="grapes-section">
            ${cardHeader("Сортове грозде",
                `Общо ${num(totalKg)} кг, ${lowGrapes} ${plural(lowGrapes, "сорт", "сорта")} на критичен минимум, ${missingGrapes} ${plural(missingGrapes, "липса", "липси")}`,
                `<label class="search search-sm">${icon("search")}<input type="search" id="grape-search" placeholder="Търсене на сорт…" aria-label="Търсене на сорт"></label>`)}
            ${grapes.length === 0 ? emptyState("grape", "Още няма регистрирани сортове. Добавете първия от формата по-долу.") : `<div class="table-wrap"><table class="table table-compact">
                <thead><tr><th>Сорт</th><th>Категория</th><th>Наличност</th><th>Добив л/кг</th><th>Крит. мин.</th><th>Статус</th><th>Добави</th></tr></thead>
                <tbody>${grapes.map((grape) => {
                    const status = stockStatus(grape.quantityKg, grape.criticalMinimumKg);
                    return `<tr data-grape-row data-search="${esc(grape.name.toLowerCase())}" data-yield="${grape.wineYieldLitersPerKg}" data-min="${grape.criticalMinimumKg}">
                        <td class="name">${esc(grape.name)}</td>
                        <td>${chip(CATEGORY[grape.category].label, CATEGORY[grape.category].chip)}</td>
                        <td><div class="stock-cell-stacked"><span class="strong">${num(grape.quantityKg)} кг</span>${stockBar(grape.quantityKg, grape.criticalMinimumKg, scale)}</div></td>
                        <td>${inlineEditButton("grape-yield", grape.id, grape.wineYieldLitersPerKg, num(grape.wineYieldLitersPerKg, 3, 2))}</td>
                        <td>${inlineEditButton("grape-min", grape.id, grape.criticalMinimumKg, num(grape.criticalMinimumKg) + " кг")}</td>
                        <td>${chip(status.label, status.tone)}</td>
                        <td>${addStockForm("grape-stock", grape.id, "quantityKg", "кг", "0.01")}</td></tr>`;
                }).join("")}</tbody></table></div>`}
        </section>
        <section class="card">
            ${cardHeader("Регистриране на нов сорт", "Всички полета са задължителни. Добивът е в литри вино на килограм грозде.")}
            <form class="form-stack" data-action="grape-create" novalidate>
                <div class="fields-5">
                    ${field({ name: "name", label: "Име на сорта", attrs: "id=\"grape-name\" required maxlength=\"100\" placeholder=\"Напр. Каберне Совиньон\"" })}
                    ${field({ name: "category", label: "Категория", options: "<option value=\"RED\">Червено</option><option value=\"WHITE\">Бяло</option>" })}
                    ${field({ name: "wineYieldLitersPerKg", label: "Добив (л/кг)", type: "number", suffix: "л/кг", attrs: "min=\"0.001\" step=\"0.001\" required placeholder=\"0,65\"" })}
                    ${field({ name: "criticalMinimumKg", label: "Критичен минимум", type: "number", suffix: "кг", value: "0", attrs: "min=\"0\" step=\"0.01\" required" })}
                    ${field({ name: "quantityKg", label: "Начално количество", type: "number", suffix: "кг", value: "0", attrs: "min=\"0\" step=\"0.01\" required" })}
                </div>
                <div class="form-actions">
                    <button class="btn btn-ghost" type="reset">Изчисти</button>
                    <button class="btn btn-primary" type="submit">${icon("check")}Регистрирай сорта</button>
                </div>
            </form>
        </section>
        <div class="section-header" id="bottles-section">
            <div class="heading"><h2 class="title">Празни бутилки</h2><p class="small muted">Наличност по размер. Силуетите са в мащаб спрямо обема.</p></div>
            ${missingBottles > 0 ? chip(`${missingBottles} ${plural(missingBottles, "размер липсва", "размера липсват")}`, "danger") : ""}
        </div>
        <div class="bottles">${bottles.map((bottle) => {
            const status = stockStatus(bottle.quantity, bottle.criticalMinimum);
            const bottleScale = Math.max(bottle.quantity, bottle.criticalMinimum) * 1.2 || 1;
            return `<section class="card bottle-card">
                <div class="bottle-top">
                    <div class="stage ${bottle.quantity <= 0 ? "is-empty" : ""}">${bottleImage(bottle.volumeMl)}</div>
                    <div class="stack grow"><span class="volume-label">${bottle.volumeMl} мл</span>
                        <span class="kpi-value"><span class="display">${num(bottle.quantity, 0)}</span><span class="kpi-unit small">бр.</span></span></div>
                </div>
                <div>${chip(status.label, status.tone)}</div>
                ${stockBar(bottle.quantity, bottle.criticalMinimum, bottleScale)}
                <div class="bottle-row"><span class="small muted grow">Крит. минимум</span>
                    ${inlineEditButton("bottle-min", bottle.id, bottle.criticalMinimum, num(bottle.criticalMinimum, 0) + " бр.").replace("class=\"inline-edit\"", "class=\"inline-edit\" style=\"width:112px\"")}</div>
                ${addStockForm("bottle-stock", bottle.id, "quantity", "бр.", "1", true)}
            </section>`;
        }).join("")}</div>`;

    document.getElementById("export-warehouse").addEventListener("click", () => {
        const rows = [["Вид", "Артикул", "Категория", "Наличност", "Мярка", "Критичен минимум", "Добив л/кг", "Статус"]];
        grapes.forEach((grape) => rows.push(["Грозде", grape.name, CATEGORY[grape.category].label, grape.quantityKg, "кг",
            grape.criticalMinimumKg, grape.wineYieldLitersPerKg, stockStatus(grape.quantityKg, grape.criticalMinimumKg).label]));
        bottles.forEach((bottle) => rows.push(["Бутилки", `${bottle.volumeMl} мл`, "", bottle.quantity, "бр.",
            bottle.criticalMinimum, "", stockStatus(bottle.quantity, bottle.criticalMinimum).label]));
        downloadCsv(`sklad-${isoDate(new Date())}.csv`, rows);
    });

    const search = document.getElementById("grape-search");
    search.addEventListener("input", () => {
        const term = search.value.trim().toLowerCase();
        content.querySelectorAll("[data-grape-row]").forEach((row) => {
            row.hidden = term !== "" && !row.dataset.search.includes(term);
        });
    });
}

function recipeRow(grapes, selectedId, kg) {
    const options = grapes.map((grape) =>
        `<option value="${grape.id}" ${grape.id === selectedId ? "selected" : ""}>${esc(grape.name)}</option>`).join("");
    return `<div class="recipe-row">
        ${field({ name: "grapeVarietyId", options, attrs: "aria-label=\"Сорт\"" })}
        ${field({ name: "quantityKg", type: "number", suffix: "кг", value: kg || "", className: "field-qty", attrs: "min=\"0.01\" step=\"0.01\" required aria-label=\"Килограма за партида\"" })}
        <button class="icon-btn" type="button" data-remove-row title="Премахни сорта" aria-label="Премахни сорта">${icon("trash")}</button>
    </div>`;
}

function updateRecipeSummary(form, grapesById) {
    const rows = Array.from(form.querySelectorAll(".recipe-row"));
    let totalKg = 0;
    let liters = 0;
    rows.forEach((row) => {
        const kg = Number(row.querySelector("input").value) || 0;
        const grape = grapesById.get(Number(row.querySelector("select").value));
        totalKg += kg;
        liters += grape ? kg * Number(grape.wineYieldLitersPerKg) : 0;
    });
    form.querySelector("[data-recipe-count]").textContent = `${rows.length} ${plural(rows.length, "сорт", "сорта")}`;
    form.querySelector("[data-total-kg]").textContent = `${num(totalKg)} кг`;
    form.querySelector("[data-yield]").textContent = `≈ ${num(liters, 1)} л`;
}

function wineCard(wine, grapesById) {
    const category = CATEGORY[wineCategory(wine, grapesById)];
    const totalKg = wine.recipe.reduce((sum, item) => sum + Number(item.quantityKg), 0);
    const items = wine.recipe.map((item, index) => ({ ...item, color: RECIPE_COLORS[index % RECIPE_COLORS.length] }));
    const bulk = Number(wine.bulkLiters);
    return `<article class="card wine-card" data-wine-card data-category="${wineCategory(wine, grapesById)}" data-search="${esc(wine.name.toLowerCase())}">
        <div class="wine-head">
            <span class="icon-circle ${category.chip}">${icon("wine", 22)}</span>
            <div class="heading"><h3 class="section-title">${esc(wine.name)}</h3>${chip(category.label, category.chip)}</div>
        </div>
        <div class="recipe">
            <div class="recipe-head"><span class="label">Рецепта, 1 партида</span><span class="total">${num(totalKg)} кг</span></div>
            <div class="proportion">${items.map((item) =>
                `<span style="flex:${Number(item.quantityKg)} 0 0;background:${item.color}" title="${esc(item.grapeVarietyName)}"></span>`).join("")}</div>
            ${items.map((item) => `<div class="recipe-item"><span class="dot dot-lg" style="background:${item.color}"></span>
                <span class="name">${esc(item.grapeVarietyName)}</span><span class="kg">${num(item.quantityKg)} кг</span>
                <span class="pct">${totalKg > 0 ? Math.round((Number(item.quantityKg) / totalKg) * 100) : 0}%</span></div>`).join("")}
        </div>
        <div class="stats">
            <div><span class="caption muted">Литри / партида</span>
                <span class="value"><span class="number">${num(wine.litersPerBatch, 1, 1)}</span><span class="caption muted">л</span></span></div>
            <div><span class="caption muted">Небутилирано</span>
                <span class="value"><span class="number ${bulk > 0 ? "" : "subtle"}">${num(bulk, 1)}</span><span class="caption muted">л</span></span>
                ${bulk > 0 ? "" : "<span class=\"caption subtle\">Няма вино за бутилиране</span>"}</div>
        </div>
    </article>`;
}

async function renderWines() {
    const [wines, grapes] = await Promise.all([api("/api/wines"), api("/api/grapes")]);
    const grapesById = new Map(grapes.map((grape) => [grape.id, grape]));
    const counts = { RED: 0, WHITE: 0 };
    wines.forEach((wine) => { counts[wineCategory(wine, grapesById)] += 1; });

    const form = grapes.length === 0
        ? `<section class="card">${cardHeader("Нов вид вино", "Задайте име и рецепта за една партида.")}
            ${emptyState("grape", "Първо трябва да има регистрирани сортове грозде в склада.")}</section>`
        : `<section class="card">
            ${cardHeader("Нов вид вино", "Задайте име и рецепта за една партида.")}
            <form class="form-stack" data-action="wine-create" novalidate>
                ${field({ name: "name", label: "Име на виното", attrs: "id=\"wine-name\" required maxlength=\"100\" placeholder=\"Напр. Гранд Резерва 2026\"" })}
                <div class="recipe-meta"><span class="label">Рецепта (кг за партида)</span><span class="caption subtle" data-recipe-count></span></div>
                <div id="recipe-rows" class="form-stack" style="gap:12px">${recipeRow(grapes, grapes[0].id)}</div>
                <button class="btn btn-ghost btn-sm align-start" type="button" id="add-recipe-row">${icon("plus")}Добави сорт</button>
                <div class="summary-box">
                    <div class="line"><span class="label">Общо за партида</span><span class="value" data-total-kg></span></div>
                    <div class="line"><span class="label">Очакван добив</span><span class="value" data-yield></span></div>
                </div>
                <div class="form-actions-split">
                    <button class="btn btn-secondary" type="reset">Отказ</button>
                    <button class="btn btn-primary" type="submit">${icon("check")}Запази</button>
                </div>
            </form>
        </section>`;

    content.innerHTML = `
        ${pageHeader("Вина и рецепти", "Видове вино и техните рецепти — колко килограма от всеки сорт влизат в една партида.",
            `${datePill()}<button class="btn btn-primary" type="button" data-focus="wine-name">${icon("plus")}Нов вид вино</button>`)}
        <div class="toolbar">
            <label class="search">${icon("search")}<input type="search" id="wine-search" placeholder="Търсене на вино…" aria-label="Търсене на вино"></label>
            <div class="segmented" id="wine-filter">
                <button type="button" class="active" data-filter="">Всички, ${wines.length}</button>
                <button type="button" data-filter="RED">${CATEGORY.RED.plural}, ${counts.RED}</button>
                <button type="button" data-filter="WHITE">${CATEGORY.WHITE.plural}, ${counts.WHITE}</button>
            </div>
        </div>
        <div class="with-aside">
            <div class="wine-grid">
                ${wines.map((wine) => wineCard(wine, grapesById)).join("")}
                <button class="add-card" type="button" data-focus="wine-name"><span class="btn btn-ghost">${icon("plus")}Добави нов вид вино</span></button>
            </div>
            ${form}
        </div>`;

    let activeFilter = "";
    const applyFilter = () => {
        const term = document.getElementById("wine-search").value.trim().toLowerCase();
        content.querySelectorAll("[data-wine-card]").forEach((card) => {
            card.hidden = (activeFilter && card.dataset.category !== activeFilter) || (term !== "" && !card.dataset.search.includes(term));
        });
    };
    document.getElementById("wine-search").addEventListener("input", applyFilter);
    document.getElementById("wine-filter").addEventListener("click", (event) => {
        const button = event.target.closest("button");
        if (!button) {
            return;
        }
        activeFilter = button.dataset.filter;
        document.querySelectorAll("#wine-filter button").forEach((item) => item.classList.toggle("active", item === button));
        applyFilter();
    });

    const wineForm = content.querySelector("form[data-action=\"wine-create\"]");
    if (wineForm) {
        const refresh = () => updateRecipeSummary(wineForm, grapesById);
        refresh();
        wineForm.addEventListener("input", refresh);
        wineForm.addEventListener("change", refresh);
        wineForm.addEventListener("reset", () => setTimeout(() => {
            document.getElementById("recipe-rows").innerHTML = recipeRow(grapes, grapes[0].id);
            clearFieldErrors(wineForm);
            refresh();
        }));
        document.getElementById("add-recipe-row").addEventListener("click", () => {
            const used = new Set(Array.from(wineForm.querySelectorAll(".recipe-row select")).map((select) => Number(select.value)));
            const next = grapes.find((grape) => !used.has(grape.id)) || grapes[0];
            document.getElementById("recipe-rows").insertAdjacentHTML("beforeend", recipeRow(grapes, next.id));
            refresh();
        });
        wineForm.addEventListener("click", (event) => {
            const remove = event.target.closest("[data-remove-row]");
            if (remove && wineForm.querySelectorAll(".recipe-row").length > 1) {
                remove.closest(".recipe-row").remove();
                refresh();
            }
        });
    }
}

function productionPreview(form, winesById, grapesById) {
    const wine = winesById.get(Number(form.elements.wineTypeId.value));
    const batches = Math.max(0, Math.floor(Number(form.elements.batches.value) || 0));
    const box = form.querySelector("[data-preview]");
    if (!wine) {
        box.innerHTML = "";
        return;
    }
    const lines = wine.recipe.map((item) => {
        const grape = grapesById.get(item.grapeVarietyId);
        const needed = Number(item.quantityKg) * batches;
        const available = grape ? Number(grape.quantityKg) : 0;
        return `<div class="line ${needed > available ? "short" : ""}"><span class="label">${esc(item.grapeVarietyName)}</span>
            <span class="value">${num(needed)} от ${num(available)} кг</span></div>`;
    }).join("");
    box.innerHTML = `${lines}<div class="line"><span class="label">Ще се получат</span>
        <span class="value">≈ ${num(Number(wine.litersPerBatch) * batches, 1)} л</span></div>`;
}

async function renderProduction() {
    const [wines, grapes, bottles, bottled] = await Promise.all([
        api("/api/wines"), api("/api/grapes"), api("/api/bottles"), api("/api/production/bottled-wines")
    ]);
    const winesById = new Map(wines.map((wine) => [wine.id, wine]));
    const grapesById = new Map(grapes.map((grape) => [grape.id, grape]));
    const wineOptions = (withBulk) => wines.map((wine) =>
        `<option value="${wine.id}">${esc(wine.name)}${withBulk ? ` — ${num(wine.bulkLiters, 1)} л` : ""}</option>`).join("");

    const forms = wines.length === 0
        ? `<section class="card">${emptyState("wine", "Първо създайте вид вино с рецепта в „Вина и рецепти“.")}</section>`
        : `<div class="row-2">
            <section class="card">
                ${cardHeader("Нова партида", "Гроздето се изписва от склада по рецептата на виното.")}
                <form class="form-stack" data-action="produce" novalidate>
                    ${field({ name: "wineTypeId", label: "Вино", options: wineOptions(false) })}
                    ${field({ name: "batches", label: "Брой партиди", type: "number", suffix: "партиди", value: "1", attrs: "min=\"1\" step=\"1\" required" })}
                    <div class="summary-box" data-preview></div>
                    <div class="form-actions"><button class="btn btn-primary" type="submit">${icon("flask")}Произведи</button></div>
                </form>
            </section>
            <section class="card">
                ${cardHeader("Бутилиране", "Системата предлага разпределение с най-малко небутилирано вино.")}
                <form class="form-stack" data-action="suggest" novalidate>
                    ${field({ name: "wineTypeId", label: "Вино (небутилирано)", options: wineOptions(true) })}
                    ${field({ name: "liters", label: "Литри за бутилиране", type: "number", suffix: "л", attrs: "min=\"0.001\" step=\"0.001\" required" })}
                    <div class="form-actions"><button class="btn btn-secondary" type="submit">${icon("calculator")}Изчисли оптимално запълване</button></div>
                </form>
                <div id="plan"></div>
            </section>
        </div>`;

    content.innerHTML = `
        ${pageHeader("Производство", "Партиди по рецептите и бутилиране с оптимално запълване на бутилките.", datePill())}
        ${forms}
        <section class="card">
            ${cardHeader("Бутилирани вина", "Наличност по вино и размер на бутилката")}
            ${bottled.length === 0 ? emptyState("bottle", "Още няма бутилирано вино.") : `<div class="table-wrap"><table class="table">
                <thead><tr><th>Вино</th><th>Бутилка</th><th class="num">Наличност</th><th class="num">Литри</th></tr></thead>
                <tbody>${bottled.map((stock) => `<tr><td class="name">${esc(stock.wineTypeName)}</td>
                    <td>${stock.bottleTypeVolumeMl} мл</td><td class="num strong">${num(stock.quantity, 0)} бр.</td>
                    <td class="num muted">${num((stock.quantity * stock.bottleTypeVolumeMl) / 1000, 2)} л</td></tr>`).join("")}</tbody></table></div>`}
        </section>`;

    const produceForm = content.querySelector("form[data-action=\"produce\"]");
    if (produceForm) {
        const refresh = () => productionPreview(produceForm, winesById, grapesById);
        refresh();
        produceForm.addEventListener("input", refresh);
        produceForm.addEventListener("change", refresh);
        const suggestForm = content.querySelector("form[data-action=\"suggest\"]");
        suggestForm.dataset.bottles = JSON.stringify(bottles);
    }
}

function renderPlan(plan, bottles) {
    const available = new Map(bottles.map((bottle) => [bottle.id, bottle.quantity]));
    document.getElementById("plan").innerHTML = `
        <form class="form-stack" data-action="bottle" data-wine="${plan.wineTypeId}" style="margin-top:20px" novalidate>
            <div class="plan-summary">
                <div class="stack"><span class="caption muted">Ще се бутилират</span>
                    <span class="value"><span class="number">${num(plan.filledMl / 1000, 3)}</span><span class="caption muted">л</span></span></div>
                <div class="stack"><span class="caption muted">Остават небутилирани</span>
                    <span class="value"><span class="number ${plan.leftoverMl > 0 ? "" : "subtle"}">${num(plan.leftoverMl, 0)}</span><span class="caption muted">мл</span></span></div>
            </div>
            <div class="plan">${plan.bottles.map((bottle) => `<div class="plan-tile">
                <div class="stage stage-sm">${bottleImage(bottle.volumeMl)}</div>
                <span class="volume-label">${bottle.volumeMl} мл</span>
                ${field({ name: String(bottle.bottleTypeId), type: "number", suffix: "бр.", value: bottle.count,
                    helper: `налични: ${num(available.get(bottle.bottleTypeId) || 0, 0)}`,
                    attrs: `min="0" step="1" max="${available.get(bottle.bottleTypeId) || 0}" required aria-label="Бутилки ${bottle.volumeMl} мл"` })}
            </div>`).join("")}</div>
            <p class="caption subtle">Можете да коригирате броя преди потвърждение.</p>
            <div class="form-actions"><button class="btn btn-primary" type="submit">${icon("check")}Бутилирай</button></div>
        </form>`;
}

async function renderReports() {
    const today = new Date();
    const monthAgo = new Date(today.getTime() - 30 * 24 * 60 * 60 * 1000);
    content.innerHTML = `
        ${pageHeader("Справки", "Наличности за произволен период: начално салдо, постъпили, изразходвани и крайно салдо.",
            `${datePill()}<button class="btn btn-secondary" type="button" id="export-report">${icon("download")}Експорт</button>`)}
        <section class="card">
            <form class="toolbar" data-action="report" style="align-items:flex-end" novalidate>
                <div class="field"><span class="field-label">Справка</span>
                    <div class="segmented" id="report-type">${Object.entries(ITEM_TYPES).map(([value, type], index) =>
                        `<button type="button" class="${index === 0 ? "active" : ""}" data-type="${value}">${type.label}</button>`).join("")}</div>
                    <input type="hidden" name="type" value="GRAPE"></div>
                ${field({ name: "from", label: "От", type: "date", value: isoDate(monthAgo), attrs: "required" })}
                ${field({ name: "to", label: "До", type: "date", value: isoDate(today), attrs: "required" })}
                <button class="btn btn-primary" type="submit">${icon("chart")}Покажи</button>
            </form>
        </section>
        <div id="report"></div>`;

    const form = content.querySelector("form[data-action=\"report\"]");
    document.getElementById("report-type").addEventListener("click", (event) => {
        const button = event.target.closest("button");
        if (!button) {
            return;
        }
        form.elements.type.value = button.dataset.type;
        document.querySelectorAll("#report-type button").forEach((item) => item.classList.toggle("active", item === button));
        loadReport(form).catch(failure);
    });
    document.getElementById("export-report").addEventListener("click", () => {
        const report = document.getElementById("report").dataset;
        if (!report.rows) {
            return;
        }
        const filter = JSON.parse(report.filter);
        const rows = [["Артикул", "Начална наличност", "Постъпили", "Изразходвани", "Крайна наличност", "Мярка"]];
        JSON.parse(report.rows).forEach((row) => rows.push([ml(row.item), row.opening, row.received, row.consumed, row.closing, ITEM_TYPES[filter.type].unit]));
        downloadCsv(`spravka-${filter.type.toLowerCase()}-${filter.from}-${filter.to}.csv`, rows);
    });
    await loadReport(form);
}

async function loadReport(form) {
    clearFieldErrors(form);
    const filter = formData(form);
    let rows;
    try {
        rows = await api("/api/reports?" + new URLSearchParams(filter).toString());
    } catch (error) {
        if (error.fieldErrors.reportFilterDto) {
            setFieldError(form, "to", "Крайната дата трябва да е след началната");
        }
        Object.entries(error.fieldErrors).forEach(([name]) => setFieldError(form, name, "Задължително поле"));
        throw error;
    }
    const type = ITEM_TYPES[filter.type];
    const totals = rows.reduce((sum, row) => ({
        opening: sum.opening + Number(row.opening), received: sum.received + Number(row.received),
        consumed: sum.consumed + Number(row.consumed), closing: sum.closing + Number(row.closing)
    }), { opening: 0, received: 0, consumed: 0, closing: 0 });
    const container = document.getElementById("report");
    container.dataset.rows = JSON.stringify(rows);
    container.dataset.filter = JSON.stringify(filter);
    container.innerHTML = `<section class="card">
        ${cardHeader(type.label, `${formatDate(filter.from)} – ${formatDate(filter.to)}, мярка: ${type.unit}`, chip(`${rows.length} ${plural(rows.length, "позиция", "позиции")}`, "neutral"))}
        ${rows.length === 0 ? emptyState("inbox", "Няма движения до края на избрания период.") : `<div class="table-wrap"><table class="table">
            <thead><tr><th>Артикул</th><th class="num">Начална наличност</th><th class="num">Постъпили</th><th class="num">Изразходвани</th><th class="num">Крайна наличност</th></tr></thead>
            <tbody>${rows.map((row) => `<tr><td class="name">${esc(ml(row.item))}</td>
                <td class="num">${num(row.opening)}</td>
                <td class="num">${Number(row.received) > 0 ? `<span style="color:var(--status-success)">+ ${num(row.received)}</span>` : num(0)}</td>
                <td class="num">${Number(row.consumed) > 0 ? `<span class="danger-text">− ${num(row.consumed)}</span>` : num(0)}</td>
                <td class="num strong">${num(row.closing)}</td></tr>`).join("")}</tbody>
            <tfoot><tr><td>Общо</td><td class="num">${num(totals.opening)}</td><td class="num">${num(totals.received)}</td>
                <td class="num">${num(totals.consumed)}</td><td class="num">${num(totals.closing)}</td></tr></tfoot>
            </table></div>`}
    </section>`;
}

async function renderNotifications(alerts) {
    const [grapes, forecasts] = await Promise.all([api("/api/grapes"), api("/api/notifications/forecasts")]);
    content.innerHTML = `
        ${pageHeader("Известия", "Позиции без наличност или на критичен минимум и прогноза кога ще стигнат минимума.", datePill())}
        <div class="row-2">
            ${alertsCard(alerts, grapes)}
            ${forecastCard(forecasts, null, "Прогнозата е линейна регресия върху наличностите от последните 60 дни.")}
        </div>`;
}

async function renderUsers() {
    const users = await api("/api/admin/users");
    content.innerHTML = `
        ${pageHeader("Потребители", "Оператори и домакини на склада. Акаунтите се създават от администратора.",
            `${datePill()}<button class="btn btn-primary" type="button" data-focus="user-name-input">${icon("plus")}Нов потребител</button>`)}
        <div class="with-aside">
            <section class="card">
                ${cardHeader("Акаунти", `${users.length} ${plural(users.length, "потребител", "потребители")}`)}
                <div class="table-wrap"><table class="table">
                    <thead><tr><th>Име</th><th>Потребителско име</th><th>Имейл</th><th>Роля</th></tr></thead>
                    <tbody>${users.map((user) => `<tr>
                        <td><div class="bottle-row"><span class="avatar avatar-sm">${esc(initials(user.name))}</span><span class="strong">${esc(user.name)}</span></div></td>
                        <td class="muted">${esc(user.username)}</td><td class="muted">${esc(user.email)}</td>
                        <td>${user.roleNames.map((role) => chip(ROLE_LABELS[role] || role, ROLE_CHIPS[role] || "neutral")).join(" ")}</td></tr>`).join("")}</tbody>
                </table></div>
            </section>
            <section class="card">
                ${cardHeader("Нов потребител", "Паролата се съобщава на служителя лично.")}
                <form class="form-stack" data-action="user-create" novalidate>
                    ${field({ name: "name", label: "Име и фамилия", attrs: "id=\"user-name-input\" required maxlength=\"100\"" })}
                    ${field({ name: "username", label: "Потребителско име", attrs: "required minlength=\"3\" maxlength=\"50\" autocomplete=\"off\"" })}
                    ${field({ name: "email", label: "Имейл", type: "email", attrs: "required" })}
                    ${field({ name: "password", label: "Парола", type: "password", helper: "Поне 6 символа", attrs: "required minlength=\"6\" maxlength=\"72\" autocomplete=\"new-password\"" })}
                    ${field({ name: "role", label: "Роля", options: "<option value=\"OPERATOR\">Оператор (винопроизводител)</option><option value=\"WAREHOUSE_KEEPER\">Домакин на склада</option>" })}
                    <div class="form-actions-split">
                        <button class="btn btn-secondary" type="reset">Отказ</button>
                        <button class="btn btn-primary" type="submit">${icon("check")}Създай</button>
                    </div>
                </form>
            </section>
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

async function submitForm(form, action, message, fieldMessages = {}) {
    clearFieldErrors(form);
    const button = form.querySelector("button[type=submit]");
    button.disabled = true;
    try {
        await action();
        if (message) {
            success(message);
        }
        await route();
    } catch (error) {
        let placed = false;
        Object.entries(error.fieldErrors || {}).forEach(([name, text]) => {
            placed = setFieldError(form, name, text) || placed;
        });
        Object.entries(fieldMessages).forEach(([name, matcher]) => {
            if (matcher.pattern.test(error.message)) {
                placed = setFieldError(form, name, matcher.text) || placed;
            }
        });
        failure(error);
    } finally {
        button.disabled = false;
    }
}

const ACTIONS = {
    "grape-create": (form) => submitForm(form, () => api("/api/grapes", { method: "POST", body: formData(form) }),
        "Сортът е регистриран.", { name: { pattern: /вече има сорт/i, text: "Сорт с това име вече съществува" } }),
    "grape-stock": (form) => submitForm(form, () => api(`/api/grapes/${form.dataset.id}/stock`,
        { method: "POST", body: formData(form) }), "Количеството е заприходено."),
    "bottle-stock": (form) => submitForm(form, () => api(`/api/bottles/${form.dataset.id}/stock`,
        { method: "POST", body: formData(form) }), "Бутилките са заприходени."),
    "wine-create": (form) => {
        const recipe = Array.from(form.querySelectorAll(".recipe-row")).map((row) => ({
            grapeVarietyId: Number(row.querySelector("select").value),
            quantityKg: row.querySelector("input").value
        }));
        return submitForm(form, () => api("/api/wines", { method: "POST", body: { name: form.elements.name.value, recipe } }),
            "Виното е създадено.", { name: { pattern: /вече има вино/i, text: "Вино с това име вече съществува" } });
    },
    "produce": (form) => submitForm(form, async () => {
        const result = await api("/api/production/batches", { method: "POST", body: formData(form) });
        success(`Произведени са ${num(result.litersProduced, 2)} л от ${result.wineTypeName}.`);
    }, null),
    "suggest": async (form) => {
        clearFieldErrors(form);
        try {
            const plan = await api("/api/production/bottling/suggestion", { method: "POST", body: formData(form) });
            renderPlan(plan, JSON.parse(form.dataset.bottles || "[]"));
        } catch (error) {
            Object.entries(error.fieldErrors).forEach(([name, text]) => setFieldError(form, name, text));
            if (/небутилирано|бутилират/i.test(error.message)) {
                setFieldError(form, "liters", error.message);
            }
            failure(error);
        }
    },
    "bottle": (form) => {
        const bottles = Array.from(form.querySelectorAll("input[type=number]")).map((input) => ({
            bottleTypeId: Number(input.name),
            count: Number(input.value) || 0
        }));
        return submitForm(form, () => api("/api/production/bottling",
            { method: "POST", body: { wineTypeId: Number(form.dataset.wine), bottles } }), "Виното е бутилирано.");
    },
    "report": (form) => loadReport(form).catch(failure),
    "user-create": (form) => submitForm(form, () => api("/api/admin/users", { method: "POST", body: formData(form) }),
        "Потребителят е създаден.", {
            username: { pattern: /потребителското име/i, text: "Потребителското име е заето" },
            email: { pattern: /имейл/i, text: "Вече има потребител с този имейл" }
        })
};

const EDIT_ACTIONS = {
    "grape-yield": (id, value, row) => api(`/api/grapes/${id}`,
        { method: "PUT", body: { wineYieldLitersPerKg: value, criticalMinimumKg: row.dataset.min } }),
    "grape-min": (id, value, row) => api(`/api/grapes/${id}`,
        { method: "PUT", body: { wineYieldLitersPerKg: row.dataset.yield, criticalMinimumKg: value } }),
    "bottle-min": (id, value) => api(`/api/bottles/${id}/minimum`,
        { method: "PUT", body: { criticalMinimum: value } })
};

function startInlineEdit(button) {
    const kind = button.dataset.edit;
    const step = kind === "grape-yield" ? "0.001" : kind === "bottle-min" ? "1" : "0.01";
    const editor = document.createElement("form");
    editor.className = "inline-edit is-active";
    editor.style.width = button.style.width || "";
    editor.innerHTML = `<input type="number" min="${kind === "grape-yield" ? "0.001" : "0"}" step="${step}" value="${esc(button.dataset.value)}" required aria-label="Нова стойност">
        <button type="submit" title="Запази" aria-label="Запази">${icon("check", 14)}</button>`;
    button.replaceWith(editor);
    const input = editor.querySelector("input");
    input.focus();
    input.select();
    let done = false;
    const cancel = () => {
        if (!done) {
            done = true;
            editor.replaceWith(button);
        }
    };
    editor.addEventListener("submit", async (event) => {
        event.preventDefault();
        if (done) {
            return;
        }
        done = true;
        try {
            await EDIT_ACTIONS[kind](button.dataset.id, input.value, editor.closest("tr"));
            success("Стойността е променена.");
            await route();
        } catch (error) {
            failure(error);
            editor.replaceWith(button);
        }
    });
    input.addEventListener("keydown", (event) => {
        if (event.key === "Escape") {
            cancel();
            button.focus();
        }
    });
    editor.addEventListener("focusout", (event) => {
        if (!editor.contains(event.relatedTarget)) {
            setTimeout(cancel, 0);
        }
    });
}

content.addEventListener("submit", (event) => {
    const action = ACTIONS[event.target.dataset.action];
    if (action) {
        event.preventDefault();
        if (!event.target.checkValidity()) {
            clearFieldErrors(event.target);
            event.target.querySelectorAll(":invalid").forEach((input) => {
                const element = input.closest(".field");
                if (element) {
                    setFieldError(event.target, element.dataset.field, input.validationMessage);
                }
            });
            return;
        }
        action(event.target);
    }
});

content.addEventListener("reset", (event) => {
    if (event.target.matches("form")) {
        clearFieldErrors(event.target);
    }
});

content.addEventListener("click", (event) => {
    const edit = event.target.closest("[data-edit]");
    if (edit) {
        startInlineEdit(edit);
        return;
    }
    const focusTarget = event.target.closest("[data-focus]");
    if (focusTarget) {
        const input = document.getElementById(focusTarget.dataset.focus);
        if (input) {
            input.scrollIntoView({ behavior: "smooth", block: "center" });
            input.focus({ preventScroll: true });
        }
        return;
    }
    const scrollTarget = event.target.closest("[data-scroll]");
    if (scrollTarget) {
        document.getElementById(scrollTarget.dataset.scroll).scrollIntoView({ behavior: "smooth", block: "start" });
        scrollTarget.parentElement.querySelectorAll("button").forEach((item) => item.classList.toggle("active", item === scrollTarget));
    }
});

document.getElementById("login-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.target;
    const errorBox = document.getElementById("login-error");
    errorBox.hidden = true;
    clearFieldErrors(form);
    const values = formData(form);
    if (!values.username || !values.password) {
        if (!values.username) {
            setFieldError(form, "username", "Въведете потребителско име");
        }
        if (!values.password) {
            setFieldError(form, "password", "Въведете парола");
        }
        return;
    }
    const button = form.querySelector("button[type=submit]");
    button.disabled = true;
    try {
        const result = await api("/api/auth/login", {
            method: "POST", body: { username: values.username, password: values.password }
        });
        saveSession(result, form.elements.remember.checked);
        form.elements.password.value = "";
        location.hash = "#dashboard";
        showApp();
    } catch (error) {
        errorBox.hidden = false;
        setFieldError(form, "username", "");
        setFieldError(form, "password", "Проверете паролата");
        form.elements.password.select();
    } finally {
        button.disabled = false;
    }
});

document.getElementById("forgot-password").addEventListener("click", () => {
    toast("warning", "Забравена парола", "Свържете се с администратора, за да ви зададе нова парола.");
});

document.getElementById("logout").addEventListener("click", () => {
    saveSession(null);
    currentView = null;
    showLogin();
});

window.addEventListener("hashchange", route);

if (session) {
    showApp();
} else {
    showLogin();
}
