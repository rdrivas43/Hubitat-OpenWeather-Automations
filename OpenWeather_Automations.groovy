/**
 *  OpenWeather Automations
 *
 *  Polls the OpenWeather "Current weather" API and runs your own rules:
 *  when the weather meets the conditions you set (temperature, wind, rain,
 *  snow, humidity, weather type, etc.), it turns switches on/off, sets
 *  dimmers and sends notifications. When the conditions clear, it can
 *  reverse the actions or restore the devices to how they were.
 *
 *  Uses OpenWeather One Call API 4.0 (needs the "One Call by Call"
 *  subscription: first 1,000 calls a day free) or, optionally, the free
 *  Current Weather API 2.5.
 *  API keys: https://home.openweathermap.org/api_keys
 *
 *  Author: rdrivas43
 *  Version: 2.3.0
 *
 *  ------------------------------------------------------------------
 *  VERSION HISTORY
 *  ------------------------------------------------------------------
 *  2.3.0  2027-01-01  Safer delete and old-reading check
 *         - "Delete this rule" asks before deleting
 *         - Fixed: the location name and %city% were always blank
 *         - The "weather data stops updating" notification also covers OpenWeather
 *           sending the same old reading again and again
 *
 *  2.2.1  2026-12-27  Namespace, retry and dark mode
 *         - Namespace changed from rdrivas43 to rdrcode, matching the other apps
 *         - A weather request that fails for a temporary reason is retried once
 *           after 30 seconds instead of waiting for the next check
 *         - A problem with one device or rule no longer stops the rest
 *         - Colors are readable in the hub's dark mode (platform 2.5.3)
 *         - Added importUrl, so Import in Apps Code fills in the address
 *
 *  2.2.0  2026-12-21  Reliability fixes
 *         - Deadband is now set per condition instead of per rule. A single
 *           rule-wide deadband could keep a rule active forever when its
 *           conditions used different units (e.g. temperature OR rain)
 *         - A deadband only holds conditions that actually became true, and
 *           can't push a threshold past the lowest / highest possible value
 *         - Pausing all rules or disabling a rule now also holds its pending
 *           clear; it runs after you resume, unless the conditions returned
 *         - An active rule can now clear when the hub is in another mode;
 *           "Only trigger in these modes" only limits new triggers
 *         - A value missing from a reading no longer clears an active rule
 *         - "Checks in a row" ignores repeats of the same weather reading
 *           (e.g. polling every 5 minutes, or "Check weather now")
 *         - Clear actions missed while the hub was off run at the next check
 *         - New optional notification when weather data stops updating
 *         - Rain and snow in inches keep 3 decimals, so light rain counts
 *         - Clearing or changing a condition's weather value also clears its
 *           old test and value
 *         - Warning when units are changed (thresholds are not converted)
 *         - No "notification sent" entry when no device is selected
 *         - Fixed: a value of 0 showed as "?" in rule descriptions; a freezing
 *           temperature of 0 °F was ignored; the empty condition slot could
 *           appear above existing conditions
 *         - API key is hidden on the settings page
 *         - Runs single-threaded so overlapping events can't overwrite
 *           each other; activity history is limited to 100 entries
 *         - Upgrading: a rule's old deadband is copied to each of its numeric
 *           conditions (check rules that mix units; a warning is logged)
 *
 *  2.1.0  2026-12-21  Simpler conditions: any match triggers
 *         - Removed the "Number of conditions" and "Trigger when ALL/ANY"
 *           settings
 *         - Each rule shows its conditions plus an empty slot to add
 *           another (up to 10); clear a condition's Weather value to
 *           remove it
 *         - A rule triggers when ANY of its conditions is true, and clears
 *           when none are
 *         - Conditions that aren't finished (no test or value yet) are
 *           skipped instead of stopping the whole rule
 *         - Upgrading: hidden conditions above the old "Number of
 *           conditions" are removed; rules that used ALL now use ANY
 *           (a warning is logged for each)
 *
 *  2.0.0  2026-12-14  OpenWeather One Call API 4.0
 *         - Uses One Call API 4.0 (data/4.0/onecall/current) by default
 *         - New "OpenWeather API" setting: One Call 4.0, or the free
 *           Current Weather 2.5 API for keys without a One Call
 *           subscription
 *         - New weather values (One Call 4.0 only): Dew point, UV index,
 *           Active weather alerts (number of alerts for your location)
 *         - New placeholders: %dew_point% %uvi% %alerts%
 *         - Clearer error messages using OpenWeather's own error text
 *           (e.g. key not subscribed to One Call 4.0, quota exceeded)
 *         - %city% now uses the hub's location name with One Call 4.0,
 *           which does not return a city name
 *         - Default check interval is now 10 minutes, matching how often
 *           One Call 4.0 updates
 *
 *  1.4.0  2026-12-14  Logging options and activity history
 *         - Separate logging switches for weather checks, triggers and
 *           actions (replaces the single "Log rule activity" switch)
 *         - Weather checks: one summary line per reading
 *         - Triggers: triggered, cleared, checks-in-a-row progress, clear
 *           delay scheduled / finished / cancelled, rule reset or deleted
 *         - Actions: every device command (on, off, level, restore) and
 *           every notification, with test runs marked "(test)"
 *         - Optional activity history page in the app (25-200 entries,
 *           newest first, colour-coded, with a Clear history button)
 *         - Errors (failed weather requests) always logged and recorded
 *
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

@Field static final String VERSION = "2.3.0"
@Field static final Integer MAX_CONDITIONS = 10
@Field static final String OW_URL_4  = "https://api.openweathermap.org/data/4.0/onecall/current"
@Field static final String OW_URL_25 = "https://api.openweathermap.org/data/2.5/weather"

@Field static final Map API_OPTIONS = [
    "onecall4": "One Call API 4.0 (needs the One Call by Call subscription, 1,000 calls/day free)",
    "current25": "Current Weather API 2.5 (free, no subscription; no dew point, UV or alerts)"
]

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
    dew_point  : "Dew point (One Call 4.0)",
    uvi        : "UV index (One Call 4.0)",
    alerts     : "Active weather alerts (One Call 4.0)",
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

// Weather values that need a One Call subscription
@Field static final List ONECALL_ONLY = ["dew_point", "uvi", "alerts"]

@Field static final Integer MAX_HISTORY = 100

@Field static final Map POLL_OPTIONS = [
    "5" : "Every 5 minutes",
    "10": "Every 10 minutes",
    "15": "Every 15 minutes",
    "30": "Every 30 minutes",
    "60": "Every hour"
]

definition(
    name: "OpenWeather Automations",
    namespace: "rdrcode",
    author: "rdrivas43",
    description: "Monitor OpenWeather and control switches, dimmers and notifications when weather conditions you define are met.",
    category: "Convenience",
    iconUrl: "",
    iconX2Url: "",
    singleInstance: false,
    singleThreaded: true,
    importUrl: "https://raw.githubusercontent.com/rdrivas43/Hubitat-OpenWeather-Automations/main/OpenWeather_Automations.groovy"
)

preferences {
    page(name: "mainPage")
    page(name: "rulePage")
    page(name: "historyPage")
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
            input "apiKey", "password", title: "OpenWeather API key", required: true, submitOnChange: true
            input "apiVersion", "enum", title: "OpenWeather API", options: API_OPTIONS, defaultValue: "onecall4",
                required: true, submitOnChange: true
            input "units", "enum", title: "Units", required: true, defaultValue: "imperial", submitOnChange: true,
                options: ["imperial": "Imperial (°F, mph, inches)", "metric": "Metric (°C, m/s, mm)"]
            if (unitsChanged()) {
                paragraph "<span style='color:#e0483a'><b>Units changed.</b> Rule values, deadbands and the freezing temperature are " +
                    "not converted. Pause all rules before clicking Done, then update them.</span>"
            }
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
        }

        section("<b>Weather data problems</b>") {
            input "staleNotify", "capability.notification", title: "Notify when weather data stops updating", multiple: true,
                required: false, submitOnChange: true
            if (settings.staleNotify) {
                input "staleMinutes", "enum", title: "After this long without data", defaultValue: "60",
                    options: ["30": "30 minutes", "60": "1 hour", "120": "2 hours", "240": "4 hours"]
            }
        }

        section("<b>Logging</b> (Hubitat Logs page)") {
            input "logWeather", "bool", title: "Log weather checks (one line per reading)", defaultValue: false
            input "logTriggers", "bool", title: "Log triggers (rules triggering and clearing, checks in a row, clear delays)", defaultValue: true
            input "logActions", "bool", title: "Log actions (every device command and notification)", defaultValue: true
            input "logEnable", "bool", title: "Enable debug logging (turns off after 30 minutes)", defaultValue: false
            paragraph "<small>Errors, such as a failed weather request, are always logged.</small>"
        }

        section("<b>Activity history</b>") {
            input "keepHistory", "bool", title: "Keep an activity history in the app", defaultValue: false, submitOnChange: true
            if (settings.keepHistory) {
                input "historySize", "enum", title: "Entries to keep", options: ["25", "50", "100"], defaultValue: "50", width: 4
                input "historyTriggers", "bool", title: "Record triggers", defaultValue: true, width: 4
                input "historyActions", "bool", title: "Record actions", defaultValue: true, width: 4
                input "historyWeather", "bool", title: "Record weather checks", defaultValue: false, width: 4
                href(name: "viewHistory", page: "historyPage", title: "View activity history",
                     description: "${((state.history ?: []) as List).size()} entries")
            }
        }
    }
}

Map historyPage() {
    dynamicPage(name: "historyPage", title: "Activity history", nextPage: "mainPage", install: false, uninstall: false) {
        section {
            List h = (state.history ?: []) as List
            if (!h) {
                paragraph "<i>No activity recorded yet.</i>"
            } else {
                paragraph historyTable(h)
            }
            input "clearHistory", "button", title: "Clear history"
        }
        section {
            paragraph "<small><span style='color:#838383'>Weather</span> · <span style='color:#3f83d6'>Trigger</span> · " +
                "<span style='color:#27925a'>Action</span> · <span style='color:#e0483a'>Error</span> — newest first</small>"
        }
    }
}

Map rulePage(Map params) {
    if (params?.ruleId != null) state.editRule = params.ruleId as Integer
    Integer id = state.editRule as Integer
    if (id != null) {
        migrateConditions(id)
        tidyConditions(id)
    }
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

        section("<b>When any of these weather conditions is true...</b>") {
            List filled = conditionSlots(id)
            Integer nextFree = (1..MAX_CONDITIONS).find { !rs(id, "c${it}_metric") } as Integer
            List shown = filled + (nextFree ? [nextFree] : [])   // empty slot always last
            shown.each { Integer i ->
                boolean isNew = !rs(id, "c${i}_metric")
                if (isNew && filled) {
                    paragraph "<b>Add another condition</b> <small>(optional; the rule triggers if any condition is true)</small>"
                } else if (!isNew) {
                    paragraph "<b>Condition</b>${filled.size() > 1 ? ' <small>(or)</small>' : ''}"
                }
                input "${p}c${i}_metric", "enum", title: isNew ? "Weather value" : "Weather value (clear to remove)",
                    options: METRICS, required: (!filled && isNew), submitOnChange: true, width: 4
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
                    input "${p}c${i}_op", "enum", title: "Test", options: OPS, required: true, width: 3
                    input "${p}c${i}_value", "decimal", title: "Value${unitLabel(metric)}", required: true, width: 2
                    input "${p}c${i}_deadband", "decimal", title: "Deadband${unitLabel(metric)}, 0 = off", defaultValue: 0, required: false, width: 3
                }
            }
            if (!nextFree) paragraph "<small>Maximum of ${MAX_CONDITIONS} conditions reached.</small>"
        }

        section("<b>Stability</b>") {
            paragraph "<small>Deadband (set on each condition above): once the condition is true, the value must move back past the " +
                "threshold by this much before it stops counting. Prevents flapping.</small>"
            input "${p}consecutive", "enum", title: "Require this many checks in a row before triggering or clearing (repeats of the same weather reading don't count)",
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
            input "${p}modes", "mode", title: "Only trigger in these modes (blank = any mode; an active rule can still clear in any mode)", multiple: true, required: false
        }

        section("<b>Status</b>") {
            paragraph ruleStatusText(id)
            input "testRule", "button", title: "Run the trigger actions now (test)", width: 4
            input "resetRule", "button", title: "Reset rule status to clear", width: 4
            if (confirmingDelete(id)) {
                paragraph "<span style='color:#e0483a'><b>Delete ${esc(ruleName(id))}?</b> Its settings can't be brought back. Devices stay as they are now.</span>"
                input "deleteYes", "button", title: "Yes, delete it", width: 4
                input "deleteNo", "button", title: "Cancel", width: 4
            } else {
                input "deleteRule", "button", title: "Delete this rule", width: 4
            }
        }

        section {
            paragraph "<small>Notification placeholders: %rule% %condition% %description% %city% %temp% %feels_like% " +
                "%humidity% %dew_point% %uvi% %alerts% %ice% %wind_speed% %wind_gust% %rain_1h% %snow_1h% %precip_1h% %clouds% %pressure% %visibility%</small>"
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
    if (settings.txtEnable != null) app.removeSetting("txtEnable")   // replaced by logTriggers / logActions in 1.4.0
    if (!settings.keepHistory) state.remove("history")
    upgrade()
    if (unitsChanged()) {
        String msg = "units changed to ${settings.units}; rule values, deadbands and the freezing temperature were not converted. Check your rules."
        log.warn "${app.label}: ${msg}"
        addHistory("error", msg)
    }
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
    state.unitsInUse = (settings.units ?: "imperial") as String
    if (state.lastOk == null) state.lastOk = now()
    state.codeVersion = VERSION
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

// Runs once after new code is installed, even if the app page was never opened
void upgrade() {
    if (state.codeVersion == VERSION) return
    (state.ruleIds ?: []).each { migrateConditions(it as Integer) }
    if (((settings.historySize ?: "50") as Integer) > MAX_HISTORY) {
        app.updateSetting("historySize", [value: MAX_HISTORY.toString(), type: "enum"])
    }
    if (state.unitsInUse == null) state.unitsInUse = (settings.units ?: "imperial") as String
    if (state.lastOk == null) state.lastOk = now()
    state.codeVersion = VERSION
    logDebug "upgraded to ${VERSION}"
}

boolean unitsChanged() {
    return state.unitsInUse != null && state.unitsInUse != ((settings.units ?: "imperial") as String)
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
        case "clearHistory":
            state.history = []
            break
        case "testRule":
            if (id != null) {
                logAction "${ruleName(id)}: test run of trigger actions"
                runActions(id, (state.weather ?: [:]) as Map, true)
            }
            break
        case "resetRule":
            if (id != null) {
                setRuleState(id, false, 0)
                setHeld(id, null)
                cancelPendingClear(id)
                logTrigger "${ruleName(id)}: status reset to clear"
            }
            break
        case "deleteRule":
            if (id != null) state.confirmDelete = [id: id, at: now()]
            break
        case "deleteNo":
            state.remove("confirmDelete")
            break
        case "deleteYes":
            if (id != null && confirmingDelete(id)) deleteRule(id)
            state.remove("confirmDelete")
            break
    }
}

// "Delete this rule" was clicked for this rule in the last two minutes
boolean confirmingDelete(Integer id) {
    Map c = state.confirmDelete as Map
    return c != null && (c.id as Integer) == id && now() - (c.at as Long) < 120000L
}

void deleteRule(Integer id) {
    String name = ruleName(id)
    state.ruleIds = (state.ruleIds ?: []).collect { it as Integer }.findAll { it != id }
    String p = "r${id}_"
    settings.keySet().findAll { it.startsWith(p) }.each { app.removeSetting(it) }
    cleanupState()
    logTrigger "${name}: rule deleted"
}

void cleanupState() {
    List keep = (state.ruleIds ?: []).collect { it.toString() }
    ["active", "streak", "saved", "clearAt", "held", "slotMetrics"].each { k ->
        Map m = (state[k] ?: [:]) as Map
        state[k] = m.findAll { key, v -> keep.contains(key.toString()) }
    }
}

/* ============================================================
 *  WEATHER POLLING
 * ============================================================ */

void poll() { requestWeather(false) }

void retryPoll() { requestWeather(true) }

void requestWeather(boolean isRetry) {
    upgrade()
    if (!settings.apiKey) {
        weatherFailed("no OpenWeather API key set")
        return
    }
    def lat = (settings.useHubLocation == false) ? settings.lat : location.latitude
    def lon = (settings.useHubLocation == false) ? settings.lon : location.longitude
    if (lat == null || lon == null) {
        weatherFailed("no location available. Set the hub location or enter latitude/longitude.")
        return
    }
    Map params = [
        uri        : isOneCall4() ? OW_URL_4 : OW_URL_25,
        query      : [lat: lat, lon: lon, appid: settings.apiKey.trim(), units: (settings.units ?: "imperial"), lang: "en"],
        contentType: "application/json",
        timeout    : 20
    ]
    logDebug "Requesting weather (${isOneCall4() ? 'One Call 4.0' : 'Current Weather 2.5'}) for ${lat}, ${lon}"
    asynchttpGet("weatherHandler", params, [retry: isRetry])
}

void weatherHandler(resp, Map data) {
    if (resp.hasError()) {
        String err = "HTTP ${resp.status}: ${owErrorText(resp)}"
        Integer code = (resp.status ?: 0) as Integer
        if (!data?.retry && (code == 0 || code == 408 || code >= 500)) {
            logDebug "OpenWeather request failed (${err}); trying again in 30 seconds"
            runIn(30, "retryPoll")      // short, so the reading still counts toward "checks in a row"
            return
        }
        switch (resp.status) {
            case 401:
                err += isOneCall4() ?
                    " (check the API key and that it is subscribed to One Call by Call; new keys and subscriptions can take up to 2 hours to activate. Or switch the OpenWeather API setting to Current Weather 2.5)" :
                    " (check your API key; new keys can take up to 2 hours to activate)"
                break
            case 429:
                err += " (daily call limit reached; raise it under Billing plans in your OpenWeather account or check less often)"
                break
        }
        weatherFailed("OpenWeather request failed — ${err}")
        return
    }
    Map j
    try {
        j = resp.getJson() as Map
    } catch (e) {
        weatherFailed("could not read the OpenWeather response: ${e.message}")
        return
    }
    if (isOneCall4() ? !(j?.data instanceof List && j.data) : !j?.main) {
        weatherFailed("unexpected OpenWeather response: ${(resp.data ?: '').toString().take(200)}")
        return
    }

    Map w = parseWeather(j)
    boolean isNew = isNewReading(w)
    state.weather = w
    state.lastUpdate = nowStr()
    // Data is as old as the reading itself: OpenWeather can answer normally with an old one
    Long readAt = w.dt != null ? (w.dt as Long) * 1000L : now()
    state.lastOk = Math.min(readAt, now())
    if (now() - (state.lastOk as Long) >= Math.max(60L, (settings.staleMinutes ?: "60") as Long) * 60000L) {
        weatherFailed("OpenWeather keeps sending an old reading from ${new Date(readAt).format('MMM d h:mm a', location.timeZone)}")
    } else {
        state.remove("lastError")
        if (state.staleSent) {
            state.remove("staleSent")
            sendStaleNotice("${app.label}: weather data is updating again")
        }
    }
    logDebug "Weather: ${w}"
    logWeather "Weather check: ${weatherSummary(w)}"
    evaluateRules(isNew)
}

// Records a failed weather check and, once data is old enough, notifies (one time per outage)
void weatherFailed(String msg) {
    state.lastError = "${nowStr()} ${msg}".toString()
    logError(msg)
    if (!settings.staleNotify || state.staleSent || state.lastOk == null) return
    Long mins = (now() - (state.lastOk as Long)).intdiv(60000L) as Long
    if (mins < ((settings.staleMinutes ?: "60") as Long)) return
    state.staleSent = true
    sendStaleNotice("${app.label}: no weather data for ${mins} minutes. Rules are holding their current state. ${msg}")
}

void sendStaleNotice(String msg) {
    List devs = (settings.staleNotify ?: []) as List
    if (!devs) return
    sendToDevices(devs, msg)
    logAction "weather data notification sent — ${msg}"
}

// True when this reading should count toward "checks in a row". Repeats don't count: the same
// OpenWeather timestamp, or a check made sooner than the data updates / the normal check interval.
boolean isNewReading(Map w) {
    def prevDt = (state.weather as Map)?.dt
    Long last = state.lastCounted as Long
    Integer pollMins = (settings.pollMinutes ?: "10") as Integer
    Integer minGap = (isOneCall4() ? Math.max(10, pollMins) : pollMins) - 1
    if (last != null) {
        if (w.dt != null && prevDt != null && (w.dt as Long) == (prevDt as Long)) return false
        if (now() - last < minGap * 60000L) return false
    }
    state.lastCounted = now()
    return true
}

// Converts either API's response into one common shape
Map normalise(Map j) {
    if (isOneCall4()) {
        Map d = ((j.data as List)[0] ?: [:]) as Map
        return [
            temp: d.temp, feels_like: d.feels_like, humidity: d.humidity, pressure: d.pressure,
            clouds: d.clouds, visibility: d.visibility, wind_speed: d.wind_speed, wind_gust: d.wind_gust,
            rain: d.rain, snow: d.snow, weather: d.weather, dew_point: d.dew_point, uvi: d.uvi,
            alerts: d.alerts != null ? (d.alerts as List).size() : 0,
            city: location.name, dt: d.dt
        ]
    }
    return [
        temp: j.main?.temp, feels_like: j.main?.feels_like, humidity: j.main?.humidity, pressure: j.main?.pressure,
        clouds: j.clouds?.all, visibility: j.visibility, wind_speed: j.wind?.speed, wind_gust: j.wind?.gust,
        rain: j.rain, snow: j.snow, weather: j.weather, dew_point: null, uvi: null, alerts: null,
        city: j.name, dt: j.dt
    ]
}

Map parseWeather(Map raw) {
    boolean imp = isImperial()
    Map j = normalise(raw)

    BigDecimal rainMm = toBD((j.rain as Map)?.get("1h")) ?: BigDecimal.ZERO
    BigDecimal snowMm = toBD((j.snow as Map)?.get("1h")) ?: BigDecimal.ZERO
    BigDecimal precipMm = rainMm + snowMm

    BigDecimal hPa = toBD(j.pressure)
    BigDecimal visM = toBD(j.visibility)
    BigDecimal speed = toBD(j.wind_speed)
    // OpenWeather omits gust when there isn't one; fall back to the sustained speed
    BigDecimal gust = toBD(j.wind_gust) ?: speed

    List weatherList = (j.weather ?: []) as List
    List ids = weatherList.collect { it?.id != null ? (it.id as Integer) : null }.findAll { it != null }

    // Ice / freezing precipitation
    BigDecimal tempNow = toBD(j.temp)
    BigDecimal freezeAt = toBD(settings.freezeTemp)
    if (freezeAt == null) freezeAt = new BigDecimal(imp ? "32" : "0")
    List ice = []
    if (ids.contains(511)) ice << "freezing_rain"
    if (ids.any { it in [611, 612, 613] }) ice << "sleet"
    if (ids.any { it in [615, 616] }) ice << "mix"
    boolean wet = rainMm > 0 || ids.any { (it >= 300 && it < 400) || (it >= 500 && it < 600) } || ice
    if (tempNow != null && tempNow <= freezeAt && wet) ice << "icing"

    return [
        temp       : r1(j.temp),
        feels_like : r1(j.feels_like),
        dew_point  : r1(j.dew_point),
        humidity   : toBD(j.humidity),
        uvi        : r1(j.uvi),
        alerts     : toBD(j.alerts),
        wind_speed : r1(speed),
        wind_gust  : r1(gust),
        rain_1h    : imp ? r3(rainMm / 25.4) : r1(rainMm),
        snow_1h    : imp ? r3(snowMm / 25.4) : r1(snowMm),
        precip_1h  : imp ? r3(precipMm / 25.4) : r1(precipMm),
        clouds     : toBD(j.clouds),
        pressure   : hPa == null ? null : (imp ? r2(hPa * 0.02953) : hPa),
        visibility : visM == null ? null : (imp ? r1(visM / 1609.34) : r1(visM / 1000)),
        condition  : weatherList ? weatherList[0]?.main : null,
        description: weatherList ? weatherList[0]?.description : null,
        conditions : weatherList.collect { it?.main }.findAll { it },
        weather_ids: ids,
        ice        : ice,
        city       : j.city,
        dt         : j.dt
    ]
}

/* ============================================================
 *  RULE EVALUATION
 * ============================================================ */

void evaluateRules(boolean isNew = true) {
    if (settings.paused) {
        logDebug "Rules paused"
        return
    }
    Map w = (state.weather ?: [:]) as Map
    if (!w) return
    (state.ruleIds ?: []).each { rid ->
        try { evaluateRule(rid as Integer, w, isNew) }
        catch (e) { logError("${ruleName(rid as Integer)}: could not be checked: ${e}") }
    }
    runOverdueClears()
}

void evaluateRule(Integer id, Map w, boolean isNew) {
    if (rs(id, "enabled") == false) return

    boolean isActive = ruleActive(id)
    Integer streak = ruleStreak(id)

    // Modes only limit new triggers; an active rule can still clear
    List modes = rs(id, "modes") as List
    if (!isActive && modes && !modes.contains(location.mode)) {
        logDebug "${ruleName(id)}: skipped, mode is ${location.mode}"
        if (streak != 0) setRuleState(id, false, 0)
        return
    }

    Map result = checkConditions(id, w, isActive)
    Boolean raw = result.met as Boolean
    if (raw == null) {
        logDebug "${ruleName(id)}: skipped, no finished conditions or a value is missing from this reading"
        return
    }
    if (isActive && raw) setHeld(id, result.slots as List)

    Integer need = ((rs(id, "consecutive") ?: "1") as Integer)

    if (raw == isActive) {
        if (streak != 0) setRuleState(id, isActive, 0)
        return
    }

    if (need > 1 && !isNew) {
        logDebug "${ruleName(id)}: same weather reading as before, not counted"
        return
    }

    streak++
    if (streak < need) {
        logTrigger "${ruleName(id)}: ${raw ? 'trigger' : 'clear'} seen on ${streak} of ${need} checks in a row — ${conditionValues(id, w)}"
        setRuleState(id, isActive, streak)
        return
    }

    setRuleState(id, raw, 0)
    setHeld(id, raw ? result.slots as List : null)
    if (raw) {
        if (cancelPendingClear(id)) {
            logTrigger "${ruleName(id)}: conditions returned during the clear delay — clear cancelled, devices left as they are"
            return
        }
        logTrigger "${ruleName(id)}: TRIGGERED — ${conditionValues(id, w)}"
        runActions(id, w, false)
    } else {
        Integer mins = ((rs(id, "clearDelay") ?: 0) as Integer)
        if (mins > 0) {
            logTrigger "${ruleName(id)}: cleared — ${conditionValues(id, w)}; clear actions in ${mins} min"
            scheduleClear(id, mins * 60)
        } else {
            logTrigger "${ruleName(id)}: cleared — ${conditionValues(id, w)}"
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
    finishClear(id)
}

void finishClear(Integer id) {
    // While paused or disabled the clear stays pending; runOverdueClears() picks it up later
    if (settings.paused || rs(id, "enabled") == false) {
        logDebug "${ruleName(id)}: clear held, rule is paused or disabled"
        return
    }
    if (!cancelPendingClear(id) || ruleActive(id)) return
    logTrigger "${ruleName(id)}: clear delay finished, running clear actions"
    runClearActions(id, (state.weather ?: [:]) as Map)
}

// Clears that came due while the hub was off, or while the rule was paused or disabled
void runOverdueClears() {
    Map m = (state.clearAt ?: [:]) as Map
    List due = m.findAll { k, v -> (v as Long) <= now() }.collect { k, v -> k as Integer }
    due.each { finishClear(it as Integer) }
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
        // Overdue ones wait for the weather check that follows, in case the conditions have returned
        Integer secs = (left < 30L ? 30L : left) as Integer
        runIn(secs, "delayedClear", [data: [id: k as Integer, at: at], overwrite: false])
    }
}

// A rule is true when ANY of its finished conditions is true.
// Returns [met: true / false / null, slots: the conditions that are true].
// met is null when nothing can be decided: no finished conditions, or a value that was
// keeping the rule active is missing from this reading.
Map checkConditions(Integer id, Map w, boolean isActive) {
    // The deadband only applies to conditions that are holding the rule active.
    // No list (rule triggered before 2.2.0) = treat them all as holding.
    List held = isActive ? heldSlots(id) : []
    List met = []
    List missing = []
    boolean any = false
    conditionSlots(id).each { Integer i ->
        boolean holding = isActive && (held == null || held.contains(i))
        Boolean r = evalCondition(id, i, w, holding)
        if (r != null) {
            any = true
            if (r) met << i
        } else if (holding && valueMissing(id, i, w)) {
            missing << i
        } else {
            logDebug "${ruleName(id)}: condition ${i} isn't finished or has no value, skipped"
        }
    }
    if (met) return [met: true, slots: met + missing]
    return [met: (any && !missing) ? false : null, slots: []]
}

Boolean conditionsMet(Integer id, Map w, boolean isActive) {
    return checkConditions(id, w, isActive).met as Boolean
}

// True when a finished numeric condition has no value in this reading.
// Values the selected API never provides don't count, or the rule could never clear.
boolean valueMissing(Integer id, int i, Map w) {
    String metric = rs(id, "c${i}_metric")
    if (!isNumeric(metric) || (!isOneCall4() && ONECALL_ONLY.contains(metric))) return false
    return rs(id, "c${i}_op") && toBD(rs(id, "c${i}_value")) != null && toBD(w[metric]) == null
}

boolean isNumeric(String metric) { return metric && !(metric in ["condition", "ice"]) }

// Slot numbers of the conditions that have a weather value chosen, in order.
// Rules from before 2.1.0 that still have "condCount" only use slots up to it.
List conditionSlots(Integer id) {
    Integer limit = rs(id, "condCount") ? ((rs(id, "condCount") as Integer)) : MAX_CONDITIONS
    return (1..MAX_CONDITIONS).findAll { it <= limit && rs(id, "c${it}_metric") }
}

// Clean-up for rules made before 2.2.0: one deadband per rule became one per condition
void migrateConditions(Integer id) {
    migrateLogic(id)
    if (rs(id, "deadband") == null) return
    BigDecimal db = toBD(rs(id, "deadband")) ?: BigDecimal.ZERO
    if (db > 0) {
        List slots = conditionSlots(id).findAll { isNumeric(rs(id, "c${it}_metric") as String) }
        slots.each { app.updateSetting("r${id}_c${it}_deadband".toString(), [value: db, type: "decimal"]) }
        if (slots.size() > 1) {
            String msg = "${ruleName(id)}: the deadband of ${db} was copied to each of its ${slots.size()} numeric conditions. Check that it suits each one."
            log.warn "${app.label}: ${msg}"
            addHistory("error", msg)
        }
    }
    app.removeSetting("r${id}_deadband".toString())
}

// Removes the old test and value when a condition's weather value is cleared or changed
void tidyConditions(Integer id) {
    Map all = (state.slotMetrics ?: [:]) as Map
    Map known = (all[id.toString()] ?: [:]) as Map
    (1..MAX_CONDITIONS).each { i ->
        String metric = rs(id, "c${i}_metric")
        String before = known[i.toString()]
        if (metric ? (before && before != metric) : true) {
            ["op", "value", "deadband", "condOp", "cond", "iceOp", "ice"].each { k ->
                if (rs(id, "c${i}_${k}") != null) app.removeSetting("r${id}_c${i}_${k}".toString())
            }
            List held = heldSlots(id)
            if (held?.contains(i)) setHeld(id, held - [i])
        }
        if (metric) known[i.toString()] = metric
        else known.remove(i.toString())
    }
    all[id.toString()] = known
    state.slotMetrics = all
}

// Rules made before 2.1.0 (ALL / ANY and "Number of conditions")
void migrateLogic(Integer id) {
    if (!rs(id, "condCount") && rs(id, "logic") == null) return
    Integer n = rs(id, "condCount") ? (rs(id, "condCount") as Integer) : MAX_CONDITIONS
    String p = "r${id}_"
    // Remove conditions that were hidden above the old "Number of conditions"
    settings.keySet().findAll { k ->
        def m = (k =~ /^r${id}_c(\d+)_/)
        m.find() && (m.group(1) as Integer) > n
    }.each { app.removeSetting(it) }
    if (rs(id, "logic") != "any" && n > 1 && conditionSlots(id).size() > 1) {
        log.warn "${app.label}: ${ruleName(id)} used ALL conditions; from 2.1.0 it triggers when ANY condition is true. Check this rule."
        addHistory("error", "${ruleName(id)}: now triggers when ANY condition is true (was ALL). Check this rule.")
    }
    app.removeSetting("${p}condCount")
    app.removeSetting("${p}logic")
}

Boolean evalCondition(Integer id, int i, Map w, boolean holding) {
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
    if (val == null) return null
    BigDecimal db = holding ? (toBD(rs(id, "c${i}_deadband")) ?: BigDecimal.ZERO) : BigDecimal.ZERO
    return compareValue(metric, op, val, th, db)
}

// The deadband widens the threshold so a true condition holds until the value really retreats.
// It stops at the lowest / highest possible value: "rain above 0.1" with a deadband of 1 clears at 0.
Boolean compareValue(String metric, String op, BigDecimal val, BigDecimal th, BigDecimal db) {
    List range = metricRange(metric)
    BigDecimal lo = range[0] as BigDecimal
    BigDecimal hi = range[1] as BigDecimal
    if (db > 0) {
        if (op in ["gt", "gte"] && lo != null && th >= lo && th - db <= lo) {
            return (op == "gt" || th > lo) ? val > lo : true
        }
        if (op in ["lt", "lte"] && hi != null && th <= hi && th + db >= hi) {
            return (op == "lt" || th < hi) ? val < hi : true
        }
    } else {
        db = BigDecimal.ZERO
    }
    switch (op) {
        case "gt":  return val >  (th - db)
        case "gte": return val >= (th - db)
        case "lt":  return val <  (th + db)
        case "lte": return val <= (th + db)
    }
    return null
}

// [lowest, highest] possible value, null = no limit. OpenWeather caps visibility at 10 km.
List metricRange(String metric) {
    switch (metric) {
        case ["humidity", "clouds"]: return [0.0, 100.0]
        case "visibility":           return [0.0, isImperial() ? 6.2 : 10.0]
        case ["wind_speed", "wind_gust", "rain_1h", "snow_1h", "precip_1h", "uvi", "alerts"]: return [0.0, null]
    }
    return [null, null]
}

/* ============================================================
 *  ACTIONS
 * ============================================================ */

void runActions(Integer id, Map w, boolean isTest) {
    List onSw  = (rs(id, "onSwitches")  ?: []) as List
    List offSw = (rs(id, "offSwitches") ?: []) as List
    List dims  = (rs(id, "dimmers")     ?: []) as List

    if (!isTest && rs(id, "clearAction") == "restore") saveDeviceStates(id, onSw + offSw + dims)

    String tag = isTest ? " (test)" : ""
    onSw.each  { d -> runDevice(id, d, "on${tag}")  { d.on() } }
    offSw.each { d -> runDevice(id, d, "off${tag}") { d.off() } }
    if (dims) {
        Integer lvl = ((rs(id, "dimLevel") ?: 100) as Integer)
        dims.each { d -> runDevice(id, d, "level ${lvl}%${tag}") { d.setLevel(lvl) } }
    }

    String msg = rs(id, "message")
    if (msg) sendNotice(id, fill(msg, id, w), tag)
}

// Runs one device command; a device that fails is logged and doesn't stop the others
void runDevice(Integer id, d, String what, Closure action) {
    try {
        action()
        logAction "${ruleName(id)}: ${d.displayName} → ${what}"
    } catch (e) {
        logError("${ruleName(id)}: ${d.displayName} → ${what} failed: ${e.message}")
    }
}

void sendToDevices(List devs, String msg) {
    devs.each { d ->
        try { d.deviceNotification(msg) } catch (e) { logError("notification to ${d.displayName} failed: ${e.message}") }
    }
}

void runClearActions(Integer id, Map w) {
    List onSw  = (rs(id, "onSwitches")  ?: []) as List
    List offSw = (rs(id, "offSwitches") ?: []) as List
    List dims  = (rs(id, "dimmers")     ?: []) as List

    switch (rs(id, "clearAction")) {
        case "reverse":
            onSw.each  { d -> runDevice(id, d, "off (reverse)") { d.off() } }
            offSw.each { d -> runDevice(id, d, "on (reverse)")  { d.on() } }
            dims.each  { d -> runDevice(id, d, "off (reverse)") { d.off() } }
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
            if (dimIds.contains(d.id.toString()) && s.lvl != null) {
                runDevice(id, d, "level ${s.lvl}% (restore)") { d.setLevel(s.lvl as Integer) }
            } else {
                runDevice(id, d, "on (restore)") { d.on() }
            }
        } else {
            runDevice(id, d, "off (restore)") { d.off() }
        }
    }
    logDebug "${ruleName(id)}: restored device states ${saved}"
}

void sendNotice(Integer id, String msg, String tag = "") {
    List devs = (rs(id, "notify") ?: []) as List
    if (!devs) return
    sendToDevices(devs, msg)
    logAction "${ruleName(id)}: notification sent${tag} — ${msg}"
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

// Conditions keeping an active rule true; null when not recorded
List heldSlots(Integer id) {
    List h = ((state.held ?: [:]) as Map)[id.toString()] as List
    return h == null ? null : h.collect { it as Integer }
}

void setHeld(Integer id, List slots) {
    Map h = (state.held ?: [:]) as Map
    if (slots == null) h.remove(id.toString())
    else h[id.toString()] = slots
    state.held = h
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
    List parts = []
    conditionSlots(id).each { Integer i ->
        String metric = rs(id, "c${i}_metric")
        if (metric == "condition") {
            String test = rs(id, "c${i}_condOp") == "not" ? "is none of" : "is"
            parts << "Weather ${test} ${((rs(id, "c${i}_cond") ?: []) as List).collect { CONDITIONS[it] ?: it }.join(' / ')}"
        } else if (metric == "ice") {
            String test = rs(id, "c${i}_iceOp") == "not" ? "NOT detected" : "detected"
            List labels = ((rs(id, "c${i}_ice") ?: []) as List).collect { ICE_TYPES[it]?.replaceAll(/ \(.*\)/, "") }
            parts << "${labels.join(' or ')} ${test}"
        } else {
            def v = rs(id, "c${i}_value")   // 0 is a valid value
            parts << "${METRICS[metric]} ${OPS[rs(id, "c${i}_op")] ?: '?'} ${v != null ? v : '?'} ${unitFor(metric)}".trim()
        }
    }
    if (!parts) parts << "(no conditions set)"
    String joiner = " OR "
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
    if (rs(id, "enabled") == false) return "<span style='color:#838383'>(disabled)</span>"
    if (ruleActive(id)) return "<span style='color:#e0483a'><b>● ACTIVE</b></span>"
    Long at = pendingClearAt(id)
    if (at && at <= now()) return "<span style='color:#c47a00'>◐ clear waiting${settings.paused ? ' (paused)' : ' for next check'}</span>"
    if (at) return "<span style='color:#c47a00'>◐ clearing at ${new Date(at).format('h:mm a', location.timeZone)}</span>"
    return "<span style='color:#27925a'>○ clear</span>"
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
    List parts = []
    conditionSlots(id).each { Integer i ->
        String m = rs(id, "c${i}_metric")
        if (m == "condition") parts << "weather ${w.description ?: ((w.conditions ?: []) as List).join('/')}"
        else if (m == "ice") parts << "ice: ${iceText(w)}"
        else parts << "${METRICS[m].toLowerCase()} ${w[m] != null ? w[m] : '?'} ${unitFor(m)}"
    }
    return parts.unique().join(", ")
}

String weatherTable() {
    Map w = (state.weather ?: [:]) as Map
    String err = state.lastError ? "<br><span style='color:#e0483a'>Last error: ${esc(state.lastError as String)}</span>" : ""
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

String unitLabel(String metric) {
    String u = unitFor(metric)
    return u ? " (${u})" : ""
}

String unitFor(String metric) {
    boolean imp = isImperial()
    switch (metric) {
        case ["temp", "feels_like", "dew_point"]:  return imp ? "°F" : "°C"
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

boolean isOneCall4() { return (settings.apiVersion ?: "onecall4") == "onecall4" }

// OpenWeather returns {"cod":..., "message":...} on errors; show its message when there is one
String owErrorText(resp) {
    try {
        def body = resp.getErrorData()
        if (body) {
            Map e = parseJson(body.toString()) as Map
            if (e?.message) return e.message.toString()
        }
    } catch (ignored) { }
    return resp.getErrorMessage() ?: "request failed"
}

boolean isImperial() { return (settings.units ?: "imperial") == "imperial" }

BigDecimal toBD(v) {
    if (v == null || v == "") return null
    try { return new BigDecimal(v.toString()) } catch (e) { return null }
}

BigDecimal r1(v) { BigDecimal b = toBD(v); return b == null ? null : b.setScale(1, BigDecimal.ROUND_HALF_UP) }
BigDecimal r3(v) { BigDecimal b = toBD(v); return b == null ? null : b.setScale(3, BigDecimal.ROUND_HALF_UP) }
BigDecimal r2(v) { BigDecimal b = toBD(v); return b == null ? null : b.setScale(2, BigDecimal.ROUND_HALF_UP) }

String nowStr() { return new Date().format("yyyy-MM-dd h:mm a", location.timeZone) }

void logDebug(String msg) { if (settings.logEnable) log.debug "${app.label}: ${msg}" }

/* ============================================================
 *  LOGGING AND ACTIVITY HISTORY
 * ============================================================ */

void logWeather(String msg) { writeLog("weather", msg, settings.logWeather == true,   settings.historyWeather == true) }
void logTrigger(String msg) { writeLog("trigger", msg, settings.logTriggers != false, settings.historyTriggers != false) }
void logAction(String msg)  { writeLog("action",  msg, settings.logActions != false,  settings.historyActions != false) }

void logError(String msg) {
    log.warn "${app.label}: ${msg}"
    addHistory("error", msg)
}

void writeLog(String cat, String msg, boolean toLog, boolean toHistory) {
    if (toLog) log.info "${app.label}: ${msg}"
    if (toHistory) addHistory(cat, msg)
}

void addHistory(String cat, String msg) {
    if (!settings.keepHistory) return
    Integer max = Math.min(((settings.historySize ?: "50") as Integer), MAX_HISTORY)
    List h = (state.history ?: []) as List
    h.add(0, [t: now(), c: cat, m: msg])
    while (h.size() > max) h.remove(h.size() - 1)
    state.history = h
}

String historyTable(List h) {
    Map colors = [weather: "#838383", trigger: "#3f83d6", action: "#27925a", error: "#e0483a"]
    String s = "<table style='border-collapse:collapse;width:100%'>"
    h.each { e ->
        String when = new Date(e.t as Long).format("MMM d h:mm:ss a", location.timeZone)
        String c = colors[e.c] ?: "inherit"
        s += "<tr style='border-bottom:1px solid rgba(128,128,128,.4)'>" +
             "<td style='padding:2px 10px 2px 0;white-space:nowrap;vertical-align:top'>${when}</td>" +
             "<td style='padding:2px 10px 2px 0;color:${c};vertical-align:top'>${(e.c ?: '').toString().capitalize()}</td>" +
             "<td style='padding:2px 0;color:${c}'>${esc(e.m as String)}</td></tr>"
    }
    return s + "</table>"
}

String weatherSummary(Map w) {
    if (!w) return "no data"
    List p = []
    p << ((w.description ?: w.condition ?: "unknown").toString().capitalize())
    if (w.temp != null) p << "${w.temp} ${unitFor('temp')} (feels ${w.feels_like} ${unitFor('temp')})"
    if (w.wind_speed != null) p << "wind ${w.wind_speed} gust ${w.wind_gust} ${unitFor('wind_speed')}"
    if (w.precip_1h != null && (w.precip_1h as BigDecimal) > 0) p << "precip ${w.precip_1h} ${unitFor('precip_1h')}"
    p << "humidity ${w.humidity}%"
    p << "ice: ${iceText(w)}"
    if (w.alerts != null && (w.alerts as BigDecimal) > 0) p << "weather alerts: ${w.alerts}"
    return p.join(", ")
}

String esc(String t) {
    return (t ?: "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
