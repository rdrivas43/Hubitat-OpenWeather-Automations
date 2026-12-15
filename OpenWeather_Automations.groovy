/**
 *  OpenWeather Automations
 *
 *  Polls the OpenWeather "Current weather" API and runs your own rules:
 *  when the weather meets the conditions you set (temperature, wind, rain,
 *  snow, humidity, weather type, etc.), it turns switches on/off, sets
 *  dimmers and sends notifications. When the conditions clear, it can
 *  reverse the actions or restore the devices to how they were.
 *
 *  Requires a free OpenWeather API key: https://home.openweathermap.org/api_keys
 *
 *  Author: rdrivas43
 *  Version: 1.3.0
 *
 *  ------------------------------------------------------------------
 *  VERSION HISTORY
 *  ------------------------------------------------------------------
 *  1.3.0  2026-12-14  Delay after conditions clear
 *         - New per-rule "Wait before running the clear actions" setting
 *           (minutes, 0 = right away)
 *         - If the conditions return during the wait, the pending clear is
 *           cancelled and devices are left as they are (no repeat trigger
 *           actions or notification)
 *         - Rule status shows "clearing" and when the clear actions will run
 *         - Pending clears survive clicking Done (they are rescheduled)
 *         - Reset and Delete cancel a pending clear
 *
 *  1.2.0  2026-12-14  Detailed weather conditions
 *         - "Weather condition" list now includes specific types using
 *           OpenWeather condition codes:
 *             Rain: light, moderate, heavy, showers
 *             Snow: light snow, snow, heavy snow (snow showers included)
 *             Freezing rain (511), Sleet / ice pellets (611-613),
 *             Rain and snow mix (615-616)
 *         - Added "Icing risk" and "Any ice" to the condition list
 *         - Rule descriptions show friendly condition names
 *         - Rule status shows the detailed description (e.g. "light snow")
 *         - Existing rules using the broad groups (Rain, Snow...) still work
 *
 *  1.1.0  2026-12-14  Ice / freezing precipitation checks
 *         - New "Ice / freezing precipitation" weather value with options:
 *           Freezing rain, Sleet / ice pellets, Rain and snow mix, Icing risk
 *         - Icing risk = rain, drizzle, sleet or freezing rain at or below
 *           the freezing temperature
 *         - New "Freezing temperature" setting (default 32 °F / 0 °C)
 *         - Ice status added to the current-weather table
 *         - New %ice% notification placeholder
 *         - Weather condition codes are now stored with each reading
 *
 *  1.0.0  2026-12-14  Initial release
 *         - Polls OpenWeather Current Weather API every 5/10/15/30/60 min
 *           using the hub location or a custom latitude/longitude
 *         - Imperial or metric units
 *         - Unlimited rules, each with up to 4 conditions (ALL / ANY):
 *           temperature, feels-like, humidity, wind speed, wind gust,
 *           rain/snow/total precipitation (last hour), cloud cover,
 *           pressure, visibility, weather condition
 *         - Actions: switches on, switches off, dimmer level, notifications
 *           with %placeholders%
 *         - On clear: do nothing, reverse, or restore previous device states
 *         - Deadband and "N checks in a row" to prevent flapping
 *         - Mode restrictions, enable/disable per rule
 *         - Per-rule status, test, reset and delete buttons
 *         - Current weather table, "Check weather now" button
 *         - Pause all rules, info and debug logging (debug auto-off 30 min)
 *  ------------------------------------------------------------------
 */

import groovy.transform.Field

@Field static final String VERSION = "1.3.0"
@Field static final String OW_URL = "https://api.openweathermap.org/data/2.5/weather"

// Order here is the order shown in menus and on the status table
@Field static final Map METRICS = [
    temp       : "Temperature",
    feels_like : "Feels-like temperature",
    humidity   : "Humidity",
    wind_speed : "Wind speed",
    wind_gust  : "Wind gust",
    rain_1h    : "Rain (last hour)",
    snow_1h    : "Snow (last hour)",
    precip_1h  : "Rain + snow (last hour)",
    clouds     : "Cloud cover",
    pressure   : "Pressure",
    visibility : "Visibility",
    condition  : "Weather condition (Rain, Snow, Thunderstorm...)",
    ice        : "Ice / freezing precipitation"
]

// OpenWeather condition codes: 511 freezing rain, 611-613 sleet, 615-616 rain and snow
@Field static final Map ICE_TYPES = [
    freezing_rain: "Freezing rain",
    sleet        : "Sleet / ice pellets",
    mix          : "Rain and snow mix",
    icing        : "Icing risk (rain, drizzle, sleet or freezing rain at or below the freezing temperature)"
]

// Keys: plain name = OpenWeather group, "id:" = specific OpenWeather condition codes, "ice:" = calculated ice check
@Field static final Map CONDITIONS = [
    "Rain"           : "Rain (any kind)",
    "id:500"         : "Rain: light rain",
    "id:501"         : "Rain: moderate rain",
    "id:502|503|504" : "Rain: heavy rain",
    "id:520|521|522|531": "Rain: showers",
    "id:511"         : "Freezing rain",
    "Snow"           : "Snow (any kind)",
    "id:600|620"     : "Snow: light snow",
    "id:601|621"     : "Snow: snow",
    "id:602|622"     : "Snow: heavy snow",
    "id:611|612|613" : "Sleet / ice pellets",
    "id:615|616"     : "Rain and snow mix",
    "ice:icing"      : "Icing risk (wet and at or below freezing)",
    "ice:any"        : "Any ice (freezing rain, sleet, mix or icing risk)",
    "Drizzle"        : "Drizzle",
    "Thunderstorm"   : "Thunderstorm",
    "Clear"          : "Clear",
    "Clouds"         : "Clouds",
    "Mist"           : "Mist",
    "Fog"            : "Fog",
    "Haze"           : "Haze",
    "Smoke"          : "Smoke",
    "Dust"           : "Dust",
    "Sand"           : "Sand",
    "Ash"            : "Volcanic ash",
    "Squall"         : "Squall",
    "Tornado"        : "Tornado"
]

@Field static final Map OPS = [
    gt : "is above",
    gte: "is at or above",
    lt : "is below",
    lte: "is at or below"
]

@Field static final Map POLL_OPTIONS = [
    "5" : "Every 5 minutes",
    "10": "Every 10 minutes",
    "15": "Every 15 minutes",
    "30": "Every 30 minutes",
    "60": "Every hour"
]

definition(
    name: "OpenWeather Automations",
    namespace: "rdrivas43",
    author: "rdrivas43",
    description: "Monitor OpenWeather and control switches, dimmers and notifications when weather conditions you define are met.",
    category: "Convenience",
    iconUrl: "",
    iconX2Url: "",
    singleInstance: false
)

preferences {
    page(name: "mainPage")
    page(name: "rulePage")
}

/* ============================================================
 *  PAGES
 * ============================================================ */

Map mainPage() {
    dynamicPage(name: "mainPage", title: "", install: true, uninstall: true) {
        section("<b>OpenWeather Automations</b> v${VERSION}") {
            label title: "App name", required: false, defaultValue: "OpenWeather Automations"
        }

        section("<b>OpenWeather settings</b>") {
            input "apiKey", "text", title: "OpenWeather API key", required: true, submitOnChange: true
            input "units", "enum", title: "Units", required: true, defaultValue: "imperial", submitOnChange: true,
                options: ["imperial": "Imperial (°F, mph, inches)", "metric": "Metric (°C, m/s, mm)"]
            input "pollMinutes", "enum", title: "How often to check the weather", required: true,
                defaultValue: "10", options: POLL_OPTIONS
            input "freezeTemp", "decimal", title: "Freezing temperature for icing risk (${isImperial() ? '°F' : '°C'}, blank = ${isImperial() ? '32' : '0'})",
                required: false
            input "useHubLocation", "bool", title: "Use the hub's location", defaultValue: true, submitOnChange: true
            if (settings.useHubLocation == false) {
                input "lat", "decimal", title: "Latitude", required: true, width: 6
                input "lon", "decimal", title: "Longitude", required: true, width: 6
            } else {
                paragraph "Hub location: ${location.latitude}, ${location.longitude}"
            }
        }

        section("<b>Current weather</b>") {
            paragraph weatherTable()
            input "refreshNow", "button", title: "Check weather now"
        }

        section("<b>Weather rules</b>") {
            List ids = state.ruleIds ?: []
            if (!ids) paragraph "<i>No rules yet. Click Add a rule to create one.</i>"
            ids.each { rid ->
                Integer id = rid as Integer
                String status = ruleStatusTag(id)
                href(name: "editRule${id}", page: "rulePage", params: [ruleId: id],
                     title: "${ruleName(id)} ${status}",
                     description: describeRule(id))
            }
            input "addRule", "button", title: "Add a rule"
        }

        section("<b>Options</b>") {
            input "paused", "bool", title: "Pause all rules (weather is still checked)", defaultValue: false
            input "txtEnable", "bool", title: "Log rule activity", defaultValue: true
            input "logEnable", "bool", title: "Enable debug logging (turns off after 30 minutes)", defaultValue: false
        }
    }
}

Map rulePage(Map params) {
    if (params?.ruleId != null) state.editRule = params.ruleId as Integer
    Integer id = state.editRule as Integer
    String p = "r${id}_"

    dynamicPage(name: "rulePage", title: "Weather rule", nextPage: "mainPage", install: false, uninstall: false) {
        if (id == null || !((state.ruleIds ?: []).collect { it as Integer }.contains(id))) {
            section { paragraph "This rule was deleted. Click <b>Next</b> to go back." }
            return
        }

        section("<b>Rule</b>") {
            input "${p}name", "text", title: "Rule name", defaultValue: "Rule ${id}", submitOnChange: true
            input "${p}enabled", "bool", title: "Rule enabled", defaultValue: true
        }

        section("<b>When the weather...</b>") {
            input "${p}condCount", "enum", title: "Number of conditions", options: ["1", "2", "3", "4"],
                defaultValue: "1", submitOnChange: true, width: 4
            Integer n = ((rs(id, "condCount") ?: "1") as Integer)
            if (n > 1) {
                input "${p}logic", "enum", title: "Trigger when", defaultValue: "all", width: 8,
                    options: ["all": "ALL conditions are true", "any": "ANY condition is true"]
            }
            for (int i = 1; i <= n; i++) {
                paragraph "<b>Condition ${i}</b>"
                input "${p}c${i}_metric", "enum", title: "Weather value", options: METRICS,
                    required: true, submitOnChange: true, width: 4
                String metric = rs(id, "c${i}_metric")
                if (metric == "condition") {
                    input "${p}c${i}_condOp", "enum", title: "Test", defaultValue: "is", width: 3,
                        options: ["is": "is one of", "not": "is none of"]
                    input "${p}c${i}_cond", "enum", title: "Conditions", options: CONDITIONS,
                        multiple: true, required: true, width: 5
                } else if (metric == "ice") {
                    input "${p}c${i}_iceOp", "enum", title: "Test", defaultValue: "is", width: 3,
                        options: ["is": "is detected", "not": "is NOT detected"]
                    input "${p}c${i}_ice", "enum", title: "Any of these", options: ICE_TYPES,
                        multiple: true, required: true, width: 5
                } else if (metric) {
                    input "${p}c${i}_op", "enum", title: "Test", options: OPS, required: true, width: 4
                    input "${p}c${i}_value", "decimal", title: "Value (${unitFor(metric)})", required: true, width: 4
                }
            }
        }

        section("<b>Stability</b>") {
            input "${p}deadband", "decimal", title: "Deadband: once triggered, the value must move back past the " +
                "threshold by this much before the rule clears (prevents flapping, 0 = off)", defaultValue: 0
            input "${p}consecutive", "enum", title: "Require this many checks in a row before triggering or clearing",
                options: ["1", "2", "3", "4", "5", "6"], defaultValue: "1"
        }

        section("<b>Then do this</b>") {
            input "${p}onSwitches", "capability.switch", title: "Turn these ON", multiple: true, required: false
            input "${p}offSwitches", "capability.switch", title: "Turn these OFF", multiple: true, required: false
            input "${p}dimmers", "capability.switchLevel", title: "Set these dimmers", multiple: true,
                required: false, submitOnChange: true
            if (rs(id, "dimmers")) {
                input "${p}dimLevel", "number", title: "Dimmer level (1-100)", range: "1..100", required: true, defaultValue: 100
            }
            input "${p}notify", "capability.notification", title: "Send a notification to", multiple: true,
                required: false, submitOnChange: true
            if (rs(id, "notify")) {
                input "${p}message", "text", title: "Notification when triggered", required: false,
                    defaultValue: "%rule%: %description%, %temp%° wind %wind_speed% gust %wind_gust%"
            }
        }

        section("<b>When the conditions clear</b>") {
            input "${p}clearAction", "enum", title: "Devices", defaultValue: "none",
                options: [
                    "none"   : "Do nothing (leave devices as they are)",
                    "reverse": "Reverse (ON devices go off, OFF devices go on, dimmers off)",
                    "restore": "Restore each device to how it was before the rule triggered"
                ]
            input "${p}clearDelay", "number", title: "Wait this many minutes before running the clear actions " +
                "(0 = right away; if the conditions return during the wait, the clear is cancelled)",
                range: "0..1440", defaultValue: 0, required: false
            if (rs(id, "notify")) {
                input "${p}clearMessage", "text", title: "Notification when cleared (leave blank for none)", required: false
            }
        }

        section("<b>Restrictions</b>") {
            input "${p}modes", "mode", title: "Only run in these modes (blank = any mode)", multiple: true, required: false
        }

        section("<b>Status</b>") {
            paragraph ruleStatusText(id)
            input "testRule", "button", title: "Run the trigger actions now (test)", width: 4
            input "resetRule", "button", title: "Reset rule status to clear", width: 4
            input "deleteRule", "button", title: "Delete this rule", width: 4
        }

        section {
            paragraph "<small>Notification placeholders: %rule% %condition% %description% %city% %temp% %feels_like% " +
                "%humidity% %ice% %wind_speed% %wind_gust% %rain_1h% %snow_1h% %precip_1h% %clouds% %pressure% %visibility%</small>"
        }
    }
}

/* ============================================================
 *  LIFECYCLE
 * ============================================================ */

void installed() {
    logDebug "installed"
    initialize()
}

void updated() {
    logDebug "updated"
    unsubscribe()
    unschedule()
    initialize()
}

void uninstalled() {
    unschedule()
}

void initialize() {
    if (state.ruleIds == null) state.ruleIds = []
    if (state.nextRuleId == null) state.nextRuleId = 1
    cleanupState()

    switch ((settings.pollMinutes ?: "10") as String) {
        case "5":  runEvery5Minutes("poll");  break
        case "15": runEvery15Minutes("poll"); break
        case "30": runEvery30Minutes("poll"); break
        case "60": runEvery1Hour("poll");     break
        default:   runEvery10Minutes("poll")
    }
    reschedulePendingClears()
    runIn(3, "poll")
    if (settings.logEnable) runIn(1800, "logsOff")
}

void logsOff() {
    log.warn "${app.label}: debug logging disabled"
    app.updateSetting("logEnable", [value: "false", type: "bool"])
}

void appButtonHandler(String btn) {
    Integer id = state.editRule as Integer
    switch (btn) {
        case "addRule":
            Integer newId = (state.nextRuleId ?: 1) as Integer
            List ids = (state.ruleIds ?: []).collect { it as Integer }
            ids << newId
            state.ruleIds = ids
            state.nextRuleId = newId + 1
            state.editRule = newId
            break
        case "refreshNow":
            poll()
            break
        case "testRule":
            if (id != null) {
                logInfo "${ruleName(id)}: test run of trigger actions"
                runActions(id, (state.weather ?: [:]) as Map, true)
            }
            break
        case "resetRule":
            if (id != null) {
                setRuleState(id, false, 0)
                cancelPendingClear(id)
            }
            break
        case "deleteRule":
            if (id != null) deleteRule(id)
            break
    }
}

void deleteRule(Integer id) {
    state.ruleIds = (state.ruleIds ?: []).collect { it as Integer }.findAll { it != id }
    String p = "r${id}_"
    settings.keySet().findAll { it.startsWith(p) }.each { app.removeSetting(it) }
    cleanupState()
    logInfo "Deleted rule ${id}"
}

void cleanupState() {
    List keep = (state.ruleIds ?: []).collect { it.toString() }
    ["active", "streak", "saved", "clearAt"].each { k ->
        Map m = (state[k] ?: [:]) as Map
        state[k] = m.findAll { key, v -> keep.contains(key.toString()) }
    }
}

/* ============================================================
 *  WEATHER POLLING
 * ============================================================ */

void poll() {
    if (!settings.apiKey) {
        log.warn "${app.label}: no OpenWeather API key set"
        return
    }
    def lat = (settings.useHubLocation == false) ? settings.lat : location.latitude
    def lon = (settings.useHubLocation == false) ? settings.lon : location.longitude
    if (lat == null || lon == null) {
        log.warn "${app.label}: no location available. Set the hub location or enter latitude/longitude."
        return
    }
    Map params = [
        uri        : OW_URL,
        query      : [lat: lat, lon: lon, appid: settings.apiKey.trim(), units: (settings.units ?: "imperial")],
        contentType: "application/json",
        timeout    : 20
    ]
    logDebug "Requesting weather for ${lat}, ${lon}"
    asynchttpGet("weatherHandler", params)
}

void weatherHandler(resp, Map data) {
    if (resp.hasError()) {
        String err = "HTTP ${resp.status}: ${resp.getErrorMessage()}"
        if (resp.status == 401) err += " (check your API key; new keys can take up to 2 hours to activate)"
        state.lastError = "${nowStr()} ${err}"
        log.warn "${app.label}: OpenWeather request failed — ${err}"
        return
    }
    Map j
    try {
        j = resp.getJson() as Map
    } catch (e) {
        state.lastError = "${nowStr()} could not read the response: ${e.message}"
        log.warn "${app.label}: ${state.lastError}"
        return
    }
    if (!j?.main) {
        state.lastError = "${nowStr()} unexpected response: ${resp.data}"
        log.warn "${app.label}: ${state.lastError}"
        return
    }

    state.weather = parseWeather(j)
    state.lastUpdate = nowStr()
    state.remove("lastError")
    logDebug "Weather: ${state.weather}"
    evaluateRules()
}

Map parseWeather(Map j) {
    boolean imp = isImperial()

    BigDecimal rainMm = toBD(j.rain?.get("1h")) ?: BigDecimal.ZERO
    BigDecimal snowMm = toBD(j.snow?.get("1h")) ?: BigDecimal.ZERO
    BigDecimal precipMm = rainMm + snowMm

    BigDecimal hPa = toBD(j.main?.pressure)
    BigDecimal visM = toBD(j.visibility)
    BigDecimal speed = toBD(j.wind?.speed)
    // OpenWeather omits gust when there isn't one; fall back to the sustained speed
    BigDecimal gust = toBD(j.wind?.gust) ?: speed

    List weatherList = (j.weather ?: []) as List
    List ids = weatherList.collect { it?.id != null ? (it.id as Integer) : null }.findAll { it != null }

    // Ice / freezing precipitation
    BigDecimal tempNow = toBD(j.main?.temp)
    BigDecimal freezeAt = toBD(settings.freezeTemp) ?: new BigDecimal(imp ? "32" : "0")
    List ice = []
    if (ids.contains(511)) ice << "freezing_rain"
    if (ids.any { it in [611, 612, 613] }) ice << "sleet"
    if (ids.any { it in [615, 616] }) ice << "mix"
    boolean wet = rainMm > 0 || ids.any { (it >= 300 && it < 400) || (it >= 500 && it < 600) } || ice
    if (tempNow != null && tempNow <= freezeAt && wet) ice << "icing"

    return [
        temp       : r1(j.main?.temp),
        feels_like : r1(j.main?.feels_like),
        humidity   : toBD(j.main?.humidity),
        wind_speed : r1(speed),
        wind_gust  : r1(gust),
        rain_1h    : imp ? r2(rainMm / 25.4) : r1(rainMm),
        snow_1h    : imp ? r2(snowMm / 25.4) : r1(snowMm),
        precip_1h  : imp ? r2(precipMm / 25.4) : r1(precipMm),
        clouds     : toBD(j.clouds?.all),
        pressure   : hPa == null ? null : (imp ? r2(hPa * 0.02953) : hPa),
        visibility : visM == null ? null : (imp ? r1(visM / 1609.34) : r1(visM / 1000)),
        condition  : weatherList ? weatherList[0]?.main : null,
        description: weatherList ? weatherList[0]?.description : null,
        conditions : weatherList.collect { it?.main }.findAll { it },
        weather_ids: ids,
        ice        : ice,
        city       : j.name
    ]
}

/* ============================================================
 *  RULE EVALUATION
 * ============================================================ */

void evaluateRules() {
    if (settings.paused) {
        logDebug "Rules paused"
        return
    }
    Map w = (state.weather ?: [:]) as Map
    if (!w) return
    (state.ruleIds ?: []).each { evaluateRule(it as Integer, w) }
}

void evaluateRule(Integer id, Map w) {
    if (rs(id, "enabled") == false) return

    List modes = rs(id, "modes") as List
    if (modes && !modes.contains(location.mode)) {
        logDebug "${ruleName(id)}: skipped, mode is ${location.mode}"
        return
    }

    boolean isActive = ruleActive(id)
    Boolean raw = conditionsMet(id, w, isActive)
    if (raw == null) {
        logDebug "${ruleName(id)}: not fully configured, skipped"
        return
    }

    Integer need = ((rs(id, "consecutive") ?: "1") as Integer)
    Integer streak = ruleStreak(id)

    if (raw == isActive) {
        if (streak != 0) setRuleState(id, isActive, 0)
        return
    }

    streak++
    if (streak < need) {
        logDebug "${ruleName(id)}: ${raw ? 'trigger' : 'clear'} seen ${streak} of ${need} checks"
        setRuleState(id, isActive, streak)
        return
    }

    setRuleState(id, raw, 0)
    if (raw) {
        if (cancelPendingClear(id)) {
            logInfo "${ruleName(id)}: conditions returned during the clear delay — clear cancelled, devices left as they are"
            return
        }
        logInfo "${ruleName(id)}: TRIGGERED — ${conditionValues(id, w)}"
        runActions(id, w, false)
    } else {
        Integer mins = ((rs(id, "clearDelay") ?: 0) as Integer)
        if (mins > 0) {
            logInfo "${ruleName(id)}: cleared — ${conditionValues(id, w)}; clear actions in ${mins} min"
            scheduleClear(id, mins * 60)
        } else {
            logInfo "${ruleName(id)}: cleared — ${conditionValues(id, w)}"
            runClearActions(id, w)
        }
    }
}

/* ============================================================
 *  DELAYED CLEAR
 * ============================================================ */

void scheduleClear(Integer id, Integer secs) {
    Long at = now() + (secs * 1000L)
    Map m = (state.clearAt ?: [:]) as Map
    m[id.toString()] = at
    state.clearAt = m
    runIn(secs, "delayedClear", [data: [id: id, at: at], overwrite: false])
}

void delayedClear(Map data) {
    Integer id = data?.id as Integer
    Long at = data?.at as Long
    if (id == null) return
    Map m = (state.clearAt ?: [:]) as Map
    // Ignore if this clear was cancelled or replaced by a newer one
    if ((m[id.toString()] as Long) != at) return
    m.remove(id.toString())
    state.clearAt = m
    if (ruleActive(id)) return
    logInfo "${ruleName(id)}: clear delay finished, running clear actions"
    runClearActions(id, (state.weather ?: [:]) as Map)
}

boolean cancelPendingClear(Integer id) {
    Map m = (state.clearAt ?: [:]) as Map
    if (!m.containsKey(id.toString())) return false
    m.remove(id.toString())
    state.clearAt = m
    return true
}

Long pendingClearAt(Integer id) {
    return (((state.clearAt ?: [:]) as Map)[id.toString()]) as Long
}

void reschedulePendingClears() {
    ((state.clearAt ?: [:]) as Map).each { k, v ->
        Long at = v as Long
        Long left = (at - now()).intdiv(1000L) as Long
        Integer secs = (left < 1L ? 1L : left) as Integer
        runIn(secs, "delayedClear", [data: [id: k as Integer, at: at], overwrite: false])
    }
}

Boolean conditionsMet(Integer id, Map w, boolean isActive) {
    Integer n = ((rs(id, "condCount") ?: "1") as Integer)
    BigDecimal db = isActive ? (toBD(rs(id, "deadband")) ?: BigDecimal.ZERO) : BigDecimal.ZERO
    List results = []
    for (int i = 1; i <= n; i++) {
        Boolean r = evalCondition(id, i, w, db)
        if (r == null) return null
        results << r
    }
    return (rs(id, "logic") == "any") ? results.any { it } : results.every { it }
}

Boolean evalCondition(Integer id, int i, Map w, BigDecimal db) {
    String metric = rs(id, "c${i}_metric")
    if (!metric) return null

    if (metric == "condition") {
        List sel = (rs(id, "c${i}_cond") ?: []) as List
        if (!sel) return null
        boolean match = sel.any { conditionMatches(it as String, w) }
        return rs(id, "c${i}_condOp") == "not" ? !match : match
    }

    if (metric == "ice") {
        List sel = (rs(id, "c${i}_ice") ?: []) as List
        if (!sel) return null
        boolean match = ((w.ice ?: []) as List).any { sel.contains(it) }
        return rs(id, "c${i}_iceOp") == "not" ? !match : match
    }

    String op = rs(id, "c${i}_op")
    BigDecimal th = toBD(rs(id, "c${i}_value"))
    if (!op || th == null) return null

    BigDecimal val = toBD(w[metric])
    if (val == null) return false

    // While the rule is active the deadband widens the threshold so it holds until the value really retreats
    switch (op) {
        case "gt":  return val >  (th - db)
        case "gte": return val >= (th - db)
        case "lt":  return val <  (th + db)
        case "lte": return val <= (th + db)
    }
    return null
}

/* ============================================================
 *  ACTIONS
 * ============================================================ */

void runActions(Integer id, Map w, boolean isTest) {
    List onSw  = (rs(id, "onSwitches")  ?: []) as List
    List offSw = (rs(id, "offSwitches") ?: []) as List
    List dims  = (rs(id, "dimmers")     ?: []) as List

    if (!isTest && rs(id, "clearAction") == "restore") saveDeviceStates(id, onSw + offSw + dims)

    onSw.each  { it.on() }
    offSw.each { it.off() }
    if (dims) {
        Integer lvl = ((rs(id, "dimLevel") ?: 100) as Integer)
        dims.each { it.setLevel(lvl) }
    }

    String msg = rs(id, "message")
    if (msg) sendNotice(id, fill(msg, id, w))
}

void runClearActions(Integer id, Map w) {
    List onSw  = (rs(id, "onSwitches")  ?: []) as List
    List offSw = (rs(id, "offSwitches") ?: []) as List
    List dims  = (rs(id, "dimmers")     ?: []) as List

    switch (rs(id, "clearAction")) {
        case "reverse":
            onSw.each  { it.off() }
            offSw.each { it.on() }
            dims.each  { it.off() }
            break
        case "restore":
            restoreDeviceStates(id, onSw + offSw + dims, dims)
            break
    }

    String msg = rs(id, "clearMessage")
    if (msg) sendNotice(id, fill(msg, id, w))
}

void saveDeviceStates(Integer id, List devices) {
    Map saved = [:]
    devices.unique { it.id.toString() }.each { d ->
        saved[d.id.toString()] = [
            sw : d.currentValue("switch"),
            lvl: d.hasCapability("SwitchLevel") ? d.currentValue("level") : null
        ]
    }
    Map all = (state.saved ?: [:]) as Map
    all[id.toString()] = saved
    state.saved = all
    logDebug "${ruleName(id)}: saved device states ${saved}"
}

void restoreDeviceStates(Integer id, List devices, List dims) {
    Map saved = (((state.saved ?: [:]) as Map)[id.toString()] ?: [:]) as Map
    List dimIds = dims.collect { it.id.toString() }
    devices.unique { it.id.toString() }.each { d ->
        Map s = saved[d.id.toString()] as Map
        if (!s) return
        if (s.sw == "on") {
            if (dimIds.contains(d.id.toString()) && s.lvl != null) d.setLevel(s.lvl as Integer)
            else d.on()
        } else {
            d.off()
        }
    }
    logDebug "${ruleName(id)}: restored device states ${saved}"
}

void sendNotice(Integer id, String msg) {
    ((rs(id, "notify") ?: []) as List).each { it.deviceNotification(msg) }
    logInfo "${ruleName(id)}: notification sent — ${msg}"
}

String fill(String msg, Integer id, Map w) {
    String out = msg.replace("%rule%", ruleName(id))
    ["condition", "description", "city"].each { k -> out = out.replace("%${k}%", (w[k] ?: "").toString()) }
    out = out.replace("%ice%", iceText(w))
    METRICS.keySet().findAll { !(it in ["condition", "ice"]) }.each { k ->
        out = out.replace("%${k}%", w[k] != null ? w[k].toString() : "?")
    }
    return out
}

/* ============================================================
 *  RULE STATE HELPERS
 * ============================================================ */

boolean ruleActive(Integer id) {
    return (((state.active ?: [:]) as Map)[id.toString()]) == true
}

Integer ruleStreak(Integer id) {
    return ((((state.streak ?: [:]) as Map)[id.toString()]) ?: 0) as Integer
}

void setRuleState(Integer id, boolean active, Integer streak) {
    Map a = (state.active ?: [:]) as Map
    Map s = (state.streak ?: [:]) as Map
    a[id.toString()] = active
    s[id.toString()] = streak
    state.active = a
    state.streak = s
}

/* ============================================================
 *  DISPLAY HELPERS
 * ============================================================ */

def rs(Integer id, String key) {
    return settings["r${id}_${key}".toString()]
}

String ruleName(Integer id) {
    return (rs(id, "name") ?: "Rule ${id}") as String
}

String describeRule(Integer id) {
    Integer n = ((rs(id, "condCount") ?: "1") as Integer)
    List parts = []
    for (int i = 1; i <= n; i++) {
        String metric = rs(id, "c${i}_metric")
        if (!metric) { parts << "(condition ${i} not set)"; continue }
        if (metric == "condition") {
            String test = rs(id, "c${i}_condOp") == "not" ? "is none of" : "is"
            parts << "Weather ${test} ${((rs(id, "c${i}_cond") ?: []) as List).collect { CONDITIONS[it] ?: it }.join(' / ')}"
        } else if (metric == "ice") {
            String test = rs(id, "c${i}_iceOp") == "not" ? "NOT detected" : "detected"
            List labels = ((rs(id, "c${i}_ice") ?: []) as List).collect { ICE_TYPES[it]?.replaceAll(/ \(.*\)/, "") }
            parts << "${labels.join(' or ')} ${test}"
        } else {
            parts << "${METRICS[metric]} ${OPS[rs(id, "c${i}_op")] ?: '?'} ${rs(id, "c${i}_value") ?: '?'} ${unitFor(metric)}"
        }
    }
    String joiner = rs(id, "logic") == "any" ? " OR " : " AND "
    List acts = []
    if (rs(id, "onSwitches"))  acts << "on: ${(rs(id, 'onSwitches') as List)*.displayName.join(', ')}"
    if (rs(id, "offSwitches")) acts << "off: ${(rs(id, 'offSwitches') as List)*.displayName.join(', ')}"
    if (rs(id, "dimmers"))     acts << "dim ${rs(id, 'dimLevel') ?: 100}%: ${(rs(id, 'dimmers') as List)*.displayName.join(', ')}"
    if (rs(id, "notify"))      acts << "notify"
    Integer delay = ((rs(id, "clearDelay") ?: 0) as Integer)
    if (delay > 0 && rs(id, "clearAction") in ["reverse", "restore"]) acts << "clear after ${delay} min"
    return "When ${parts.join(joiner)}" + (acts ? " → ${acts.join('; ')}" : " → (no actions)")
}

String ruleStatusTag(Integer id) {
    if (rs(id, "enabled") == false) return "<span style='color:gray'>(disabled)</span>"
    if (ruleActive(id)) return "<span style='color:#c00'><b>● ACTIVE</b></span>"
    Long at = pendingClearAt(id)
    if (at) return "<span style='color:#d80'>◐ clearing at ${new Date(at).format('h:mm a', location.timeZone)}</span>"
    return "<span style='color:green'>○ clear</span>"
}

String ruleStatusText(Integer id) {
    Map w = (state.weather ?: [:]) as Map
    String s = "Status: ${ruleStatusTag(id)}"
    if (w) s += "<br>Current values: ${conditionValues(id, w)}"
    Boolean now = w ? conditionsMet(id, w, ruleActive(id)) : null
    if (now != null) s += "<br>Conditions met right now: <b>${now ? 'yes' : 'no'}</b>"
    return s
}

String conditionValues(Integer id, Map w) {
    Integer n = ((rs(id, "condCount") ?: "1") as Integer)
    List parts = []
    for (int i = 1; i <= n; i++) {
        String m = rs(id, "c${i}_metric")
        if (!m) continue
        if (m == "condition") parts << "weather ${w.description ?: ((w.conditions ?: []) as List).join('/')}"
        else if (m == "ice") parts << "ice: ${iceText(w)}"
        else parts << "${METRICS[m].toLowerCase()} ${w[m] != null ? w[m] : '?'} ${unitFor(m)}"
    }
    return parts.unique().join(", ")
}

String weatherTable() {
    Map w = (state.weather ?: [:]) as Map
    String err = state.lastError ? "<br><span style='color:#c00'>Last error: ${state.lastError}</span>" : ""
    if (!w) return "<i>No weather data yet. Enter your API key, click Done, then come back.</i>${err}"

    String s = "<b>${w.city ?: ''}</b> — ${(w.description ?: w.condition ?: '').toString().capitalize()}<br>"
    s += "<table style='border-collapse:collapse;margin-top:4px'>"
    METRICS.each { k, label ->
        if (k == "condition") return
        if (k == "ice") {
            s += "<tr><td style='padding:1px 16px 1px 0'>${label}</td><td><b>${iceText(w)}</b></td></tr>"
            return
        }
        String v = w[k] != null ? "${w[k]} ${unitFor(k)}" : "—"
        s += "<tr><td style='padding:1px 16px 1px 0'>${label}</td><td><b>${v}</b></td></tr>"
    }
    s += "</table><small>Updated ${state.lastUpdate ?: 'never'}</small>${err}"
    return s
}

String unitFor(String metric) {
    boolean imp = isImperial()
    switch (metric) {
        case ["temp", "feels_like"]:               return imp ? "°F" : "°C"
        case ["humidity", "clouds"]:               return "%"
        case ["wind_speed", "wind_gust"]:          return imp ? "mph" : "m/s"
        case ["rain_1h", "snow_1h", "precip_1h"]:  return imp ? "in" : "mm"
        case "pressure":                           return imp ? "inHg" : "hPa"
        case "visibility":                         return imp ? "mi" : "km"
    }
    return ""
}

/* ============================================================
 *  UTILITIES
 * ============================================================ */

boolean conditionMatches(String key, Map w) {
    if (key.startsWith("id:")) {
        List codes = key.substring(3).tokenize("|").collect { it as Integer }
        return ((w.weather_ids ?: []) as List).any { codes.contains(it as Integer) }
    }
    if (key.startsWith("ice:")) {
        List ice = (w.ice ?: []) as List
        String k = key.substring(4)
        return k == "any" ? !ice.isEmpty() : ice.contains(k)
    }
    return ((w.conditions ?: []) as List).contains(key)
}

String iceText(Map w) {
    List ice = (w.ice ?: []) as List
    return ice ? ice.collect { ICE_TYPES[it]?.replaceAll(/ \(.*\)/, "") }.join(", ") : "None"
}

boolean isImperial() { return (settings.units ?: "imperial") == "imperial" }

BigDecimal toBD(v) {
    if (v == null || v == "") return null
    try { return new BigDecimal(v.toString()) } catch (e) { return null }
}

BigDecimal r1(v) { BigDecimal b = toBD(v); return b == null ? null : b.setScale(1, BigDecimal.ROUND_HALF_UP) }
BigDecimal r2(v) { BigDecimal b = toBD(v); return b == null ? null : b.setScale(2, BigDecimal.ROUND_HALF_UP) }

String nowStr() { return new Date().format("yyyy-MM-dd h:mm a", location.timeZone) }

void logDebug(String msg) { if (settings.logEnable) log.debug "${app.label}: ${msg}" }
void logInfo(String msg)  { if (settings.txtEnable != false) log.info "${app.label}: ${msg}" }
