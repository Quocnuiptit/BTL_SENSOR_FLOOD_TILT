const state = {
    config: null,
    status: null,
    readings: [],
    alerts: []
};

const levelClassMap = {
    NORMAL: "level-normal",
    WATCH: "level-watch",
    WARNING: "level-warning",
    CRITICAL: "level-critical"
};

async function fetchDashboard() {
    const response = await fetch("/api/dashboard?limit=20");
    if (!response.ok) {
        throw new Error("Could not load dashboard data");
    }
    const data = await response.json();
    state.config = data.config;
    state.status = data.status;
    state.readings = data.readings ?? [];
    state.alerts = data.alerts ?? [];
    render();
}

function render() {
    renderHero();
    renderStatus();
    renderGauge();
    renderConfig();
    renderTables();
}

function renderHero() {
    const level = state.status?.overallLevel ?? "NORMAL";
    const latest = state.status?.latestReading;
    const heroAlert = document.getElementById("heroAlert");
    heroAlert.textContent = level;
    heroAlert.className = `hero-alert ${levelClassMap[level] ?? ""}`;

    const meta = latest
        ? `Device ${latest.deviceId} | Water ${latest.waterLevel} | Earthquake ${latest.earthquake}`
        : "No telemetry received yet.";
    document.getElementById("heroMeta").textContent = meta;
}

function renderStatus() {
    const latest = state.status?.latestReading;
    const cfg = state.config ?? {};

    document.getElementById("mqttBadge").textContent = state.status?.mqttConnected ? "MQTT Online" : "MQTT Offline";
    document.getElementById("mqttBadge").className = `badge ${state.status?.mqttConnected ? "level-normal" : "level-warning"}`;
    document.getElementById("deviceId").textContent = latest?.deviceId ?? cfg.deviceId ?? "-";
    document.getElementById("waterLevel").textContent = latest?.waterLevel ?? "-";
    document.getElementById("quakeState").textContent = latest ? String(latest.earthquake) : "-";
    document.getElementById("floodState").textContent = latest ? String(latest.flood) : "-";
    document.getElementById("totalReadings").textContent = state.status?.totalReadings ?? 0;
    document.getElementById("totalAlerts").textContent = state.status?.totalAlerts ?? 0;
    document.getElementById("lastUpdated").textContent = latest?.recordedAt
        ? `Updated ${formatDate(latest.recordedAt)}`
        : "No data yet";
}

function renderGauge() {
    const cfg = state.config ?? {};
    const latestWater = state.status?.latestReading?.waterLevel ?? 0;
    const warningThreshold = cfg.warningThreshold ?? 0;
    const floodThreshold = cfg.floodThreshold ?? 2500;

    document.getElementById("waterGaugeValue").textContent = `${latestWater} / 4095`;
    document.getElementById("warningThresholdLabel").textContent = `Warning: ${warningThreshold}`;
    document.getElementById("floodThresholdLabel").textContent = `Flood: ${floodThreshold}`;

    document.getElementById("waterGaugeFill").style.width = `${Math.min(100, (latestWater / 4095) * 100)}%`;
    document.getElementById("warningMarker").style.left = `${Math.min(100, (warningThreshold / 4095) * 100)}%`;
    document.getElementById("floodMarker").style.left = `${Math.min(100, (floodThreshold / 4095) * 100)}%`;
}

function renderConfig() {
    const cfg = state.config;
    if (!cfg) {
        return;
    }

    setValue("cfgDeviceId", cfg.deviceId);
    setValue("cfgBrokerUri", cfg.brokerUri);
    setValue("cfgSensorTopic", cfg.sensorTopic);
    setValue("cfgCommandTopic", cfg.commandTopic);
    setValue("cfgWarningThreshold", cfg.warningThreshold);
    setValue("cfgFloodThreshold", cfg.floodThreshold);
}

function renderTables() {
    const readingsTable = document.getElementById("readingsTable");
    if (!state.readings.length) {
        readingsTable.innerHTML = `<div class="empty-state">No telemetry to display.</div>`;
    } else {
        const rows = state.readings.map((item) => `
            <tr>
                <td>${formatDate(item.recordedAt)}</td>
                <td>${escapeHtml(item.deviceId)}</td>
                <td>${item.waterLevel}</td>
                <td>${item.earthquake}</td>
                <td>${item.flood}</td>
                <td class="${levelClassMap[item.alertLevel] ?? ""}">${item.alertLevel}</td>
                <td>${escapeHtml(item.sourceTopic ?? "-")}</td>
            </tr>
        `).join("");

        readingsTable.innerHTML = `
            <table>
                <thead>
                    <tr>
                        <th>Time</th>
                        <th>Device</th>
                        <th>Water</th>
                        <th>Quake</th>
                        <th>Flood</th>
                        <th>Level</th>
                        <th>Source</th>
                    </tr>
                </thead>
                <tbody>${rows}</tbody>
            </table>
        `;
    }

    const alertsList = document.getElementById("alertsList");
    if (!state.alerts.length) {
        alertsList.innerHTML = `<div class="empty-state">No alerts yet.</div>`;
        return;
    }

    alertsList.innerHTML = state.alerts.map((item) => `
        <article class="alert-item">
            <strong class="${levelClassMap[item.alertLevel] ?? ""}">${item.alertLevel}</strong>
            <div>${formatDate(item.recordedAt)} | ${escapeHtml(item.deviceId)}</div>
            <div>Water ${item.waterLevel} | Quake ${item.earthquake} | Flood ${item.flood}</div>
        </article>
    `).join("");
}

function setValue(id, value) {
    const element = document.getElementById(id);
    if (element && document.activeElement !== element) {
        element.value = value ?? "";
    }
}

function formatDate(value) {
    if (!value) {
        return "-";
    }
    return new Date(value).toLocaleString("vi-VN");
}

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

async function submitConfig(event) {
    event.preventDefault();
    const payload = {
        deviceId: document.getElementById("cfgDeviceId").value.trim(),
        brokerUri: document.getElementById("cfgBrokerUri").value.trim(),
        sensorTopic: document.getElementById("cfgSensorTopic").value.trim(),
        commandTopic: document.getElementById("cfgCommandTopic").value.trim(),
        warningThreshold: Number(document.getElementById("cfgWarningThreshold").value),
        floodThreshold: Number(document.getElementById("cfgFloodThreshold").value)
    };

    const response = await fetch("/api/config", {
        method: "PUT",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
    });

    const messageNode = document.getElementById("configMessage");
    if (!response.ok) {
        messageNode.textContent = "Could not update config.";
        return;
    }

    const data = await response.json();
    messageNode.textContent = data.message;
    await fetchDashboard();
}

async function submitManual(event) {
    event.preventDefault();
    const payload = {
        water: Number(document.getElementById("manualWater").value),
        quake: document.getElementById("manualQuake").value === "true"
    };

    const response = await fetch("/api/ingest/manual", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
    });

    const messageNode = document.getElementById("manualMessage");
    if (!response.ok) {
        messageNode.textContent = "Could not send sample telemetry.";
        return;
    }

    messageNode.textContent = "Sample telemetry stored.";
    await fetchDashboard();
}

async function bootstrap() {
    document.getElementById("configForm").addEventListener("submit", submitConfig);
    document.getElementById("ingestForm").addEventListener("submit", submitManual);

    await fetchDashboard();
    window.setInterval(fetchDashboard, 5000);
}

bootstrap().catch((error) => {
    document.getElementById("heroMeta").textContent = error.message;
});
