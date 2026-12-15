# OpenWeather Automations for Hubitat

A Hubitat Elevation app that checks the weather from [OpenWeather](https://openweathermap.org/) and turns devices on or off when the conditions you set are met. Example uses: turning on heated deck mats when it snows or ices, closing things up when wind gusts get high, or getting a notification for freezing rain.

**Current version:** 1.4.0 (see [Version history](#version-history))

---

## Contents

- [Features](#features)
- [Requirements](#requirements)
- [Installation](#installation)
- [Updating](#updating)
- [Setup](#setup)
- [Creating a rule](#creating-a-rule)
- [Weather values you can test](#weather-values-you-can-test)
- [Weather conditions list](#weather-conditions-list)
- [Ice and freezing precipitation](#ice-and-freezing-precipitation)
- [Actions](#actions)
- [When conditions clear](#when-conditions-clear)
- [Preventing flapping: deadband and checks in a row](#preventing-flapping-deadband-and-checks-in-a-row)
- [Notification placeholders](#notification-placeholders)
- [Example rules](#example-rules)
- [Status and testing](#status-and-testing)
- [Logging and activity history](#logging-and-activity-history)
- [Troubleshooting](#troubleshooting)
- [Limitations](#limitations)
- [Repository layout and older versions](#repository-layout-and-older-versions)
- [Version history](#version-history)

---

## Features

- Uses the free OpenWeather **Current Weather** API (no paid plan needed)
- Checks the weather every 5, 10, 15, 30 or 60 minutes
- Uses the hub's location, or a latitude/longitude you enter
- Imperial (°F, mph, inches) or metric (°C, m/s, mm) units
- As many rules as you want, each with up to **4 conditions** joined by **ALL** or **ANY**
- Tests temperature, feels-like, humidity, wind speed, wind gust, rain, snow, total precipitation, cloud cover, pressure, visibility and weather type
- Detailed weather types: light/heavy rain, light/heavy snow, **freezing rain**, **sleet**, **rain and snow mix**
- Calculated **icing risk**: rain, drizzle or sleet at or below freezing
- Actions: turn switches on, turn switches off, set dimmer levels, send notifications
- When conditions clear: do nothing, reverse the actions, or **restore each device to how it was**
- Optional **delay after the conditions clear** before devices are switched back
- **Deadband** and **checks in a row** settings to stop devices from switching back and forth
- Mode restrictions and an enable/disable switch per rule
- Current-weather table, per-rule status, and test/reset/delete buttons
- Separate logging switches for **weather checks**, **triggers** and **actions**
- Optional **activity history** page inside the app
- Single file: no separate driver needed

---

## Requirements

- A Hubitat Elevation hub
- A free OpenWeather account and API key: <https://home.openweathermap.org/api_keys>

> New OpenWeather API keys can take **up to 2 hours** to start working. Until then, requests fail with HTTP 401.

The free plan allows far more calls than this app makes. Checking every 5 minutes uses about 288 calls a day per app instance.

---

## Installation

1. In Hubitat, go to **Apps Code** → **+ New App**.
2. Paste the contents of [`OpenWeather_Automations.groovy`](OpenWeather_Automations.groovy).
3. Click **Save**.
4. Go to **Apps** → **+ Add User App** → **OpenWeather Automations**.
5. Continue with [Setup](#setup).

You can install the app more than once (for example, one copy per property with its own location).

---

## Updating

1. Go to **Apps Code** and open **OpenWeather Automations**.
2. Replace all the code with the new version and click **Save**.
3. Open the app and click **Done** so it reschedules.

Your existing rules and settings are kept. To go back to an older version, see [Repository layout and older versions](#repository-layout-and-older-versions).

---

## Setup

Open the app and fill in **OpenWeather settings**:

| Setting | What it does |
|---|---|
| **App name** | The name shown in your Apps list. |
| **OpenWeather API key** | Your key from OpenWeather. |
| **Units** | Imperial (°F, mph, inches) or Metric (°C, m/s, mm). Thresholds in your rules use these units. |
| **How often to check the weather** | 5, 10, 15, 30 or 60 minutes. |
| **Freezing temperature for icing risk** | The temperature used for the icing-risk check. Blank = 32 °F / 0 °C. Raise it (for example to 34 °F) for earlier warning. |
| **Use the hub's location** | On: uses the location set in Hubitat **Settings → Location**. Off: enter a latitude and longitude. |

Click **Done**, then reopen the app. The **Current weather** section shows the latest reading. Click **Check weather now** to refresh it at any time.

---

## Creating a rule

On the main page, click **Add a rule**, then click the new rule to open it.

1. **Rule name** and **Rule enabled**.
2. **When the weather...**
   - Choose the **Number of conditions** (1–4).
   - With 2 or more, choose whether **ALL** or **ANY** of them must be true.
   - For each condition, pick a **Weather value**, then a test and a value.
3. **Stability**: optional deadband and checks in a row (see [below](#preventing-flapping-deadband-and-checks-in-a-row)).
4. **Then do this**: devices to turn on or off, dimmers to set, and notifications.
5. **When the conditions clear**: what to do with the devices, an optional wait before doing it, and an optional clear notification.
6. **Restrictions**: only run in certain modes.
7. Click **Next** to return to the main page, then **Done**.

The main page lists every rule with a summary and its status:
**● ACTIVE** (conditions met and actions run), **◐ clearing at** *time* (waiting out the clear delay), **○ clear**, or **(disabled)**.

---

## Weather values you can test

Number-based values use the tests **is above**, **is at or above**, **is below** and **is at or below**.

| Weather value | Imperial | Metric | Notes |
|---|---|---|---|
| Temperature | °F | °C | |
| Feels-like temperature | °F | °C | Includes wind chill / heat index |
| Humidity | % | % | |
| Wind speed | mph | m/s | Sustained wind |
| Wind gust | mph | m/s | Uses wind speed when no gust is reported |
| Rain (last hour) | in | mm | 0 when no rain is reported |
| Snow (last hour) | in | mm | Liquid equivalent, 0 when no snow is reported |
| Rain + snow (last hour) | in | mm | Total of both |
| Cloud cover | % | % | |
| Pressure | inHg | hPa | |
| Visibility | mi | km | OpenWeather caps visibility at 10 km |
| Weather condition | — | — | Choose from a list (see below) |
| Ice / freezing precipitation | — | — | See [Ice and freezing precipitation](#ice-and-freezing-precipitation) |

---

## Weather conditions list

For **Weather condition**, choose **is one of** or **is none of** and select one or more options. The condition is true if any selected option matches.

| Option | Matches (OpenWeather condition codes) |
|---|---|
| Rain (any kind) | Any rain group report |
| Rain: light rain | 500 |
| Rain: moderate rain | 501 |
| Rain: heavy rain | 502, 503, 504 |
| Rain: showers | 520, 521, 522, 531 |
| Freezing rain | 511 |
| Snow (any kind) | Any snow group report (includes sleet and mix) |
| Snow: light snow | 600, 620 |
| Snow: snow | 601, 621 |
| Snow: heavy snow | 602, 622 |
| Sleet / ice pellets | 611, 612, 613 |
| Rain and snow mix | 615, 616 |
| Icing risk | Calculated, see below |
| Any ice | Freezing rain, sleet, mix or icing risk |
| Drizzle, Thunderstorm, Clear, Clouds | OpenWeather groups |
| Mist, Fog, Haze, Smoke, Dust, Sand, Volcanic ash, Squall, Tornado | OpenWeather atmosphere types |

The full list of OpenWeather codes is at <https://openweathermap.org/weather-conditions>.

---

## Ice and freezing precipitation

OpenWeather reports freezing rain under "Rain" and sleet under "Snow", and has no "ice" condition. The app works these out from the condition codes and the temperature:

| Ice type | Detected when |
|---|---|
| Freezing rain | Code 511 is reported |
| Sleet / ice pellets | Code 611, 612 or 613 is reported |
| Rain and snow mix | Code 615 or 616 is reported |
| Icing risk | Temperature is at or below the **Freezing temperature** setting **and** rain, drizzle, sleet or freezing rain is reported (or rain fell in the last hour) |

You can use these two ways, and both behave the same:

- **Weather condition** → pick Freezing rain, Sleet / ice pellets, Rain and snow mix, Icing risk or Any ice, or
- **Ice / freezing precipitation** → **is detected** / **is NOT detected** and pick the ice types.

The current-weather table shows the ice status (for example "Freezing rain, Icing risk" or "None").

---

## Actions

| Action | Details |
|---|---|
| **Turn these ON** | Any switch devices |
| **Turn these OFF** | Any switch devices |
| **Set these dimmers** | Dimmer devices set to a level (1–100) |
| **Send a notification to** | Any notification devices (Hubitat mobile app, Pushover, etc.) with your own message |

Actions run once when a rule triggers, not on every weather check.

---

## When conditions clear

| Option | What happens |
|---|---|
| **Do nothing** | Devices stay as they are. |
| **Reverse** | Devices that were turned on are turned off, devices that were turned off are turned on, and dimmers are turned off. |
| **Restore** | Each device goes back to the on/off state (and dimmer level) it had right before the rule triggered. |

You can also send a separate notification when the conditions clear (leave it blank for none).

### Delay after the conditions clear

**Wait this many minutes before running the clear actions** holds off the clear actions (and the clear notification) after the weather stops matching. Use it to keep devices running for a while after a storm ends, for example letting heated mats melt what's left on the deck.

- **0** (default) runs the clear actions right away.
- During the wait, the rule shows **◐ clearing at** *time*.
- If the conditions come back during the wait, the clear is **cancelled** and the devices stay as they are. The trigger actions and notification are not repeated, because nothing was switched back.
- Clicking **Done** in the app keeps any pending clear; it is rescheduled automatically.
- **Reset rule status to clear** and **Delete this rule** cancel a pending clear.
- **Pause all rules** and disabling the rule don't stop a clear that is already waiting.
- Placeholders in the clear notification use the latest weather reading when the clear actions run, not the reading when the rule cleared.
- If **Devices** is set to **Do nothing** and there's no clear notification, the delay has no effect.

The delay starts after the rule clears, so it adds to any **checks in a row** setting. Example: checks every 10 minutes, 2 checks in a row, and a 30-minute delay means devices switch back about 40 minutes after the weather first stops matching.

---

## Preventing flapping: deadband and checks in a row

### Deadband

The deadband keeps a rule from switching back and forth when a value hovers around your threshold. It only applies **after the rule has triggered**: it widens the threshold so the rule holds until the value really moves away.

Example: trigger when **Temperature is at or below 32 °F**, deadband **2**.

- Triggers at 32 °F or below (the deadband doesn't change when it triggers).
- Stays active until the temperature rises **above 34 °F**.
- Triggers again only at 32 °F or below.

For "above" tests it works the other way. With **Wind gust is above 30 mph** and a deadband of 5, the rule stays active until gusts drop to 25 mph or below.

Notes:

- It uses each condition's own units (2 = 2 °F for temperature, 2 mph for wind, 2 % for humidity).
- One deadband applies to every number-based condition in the rule. If a rule mixes very different values, split it into separate rules.
- It doesn't affect Weather condition or Ice checks, which are either reported or not.
- 0 turns it off (the default).

### Checks in a row

**Require this many checks in a row before triggering or clearing** makes the rule wait until the weather has disagreed with the rule's current state on that many weather checks in a row. A single odd reading can't flip it.

With a setting of 3, the rule triggers only after three checks in a row meet the conditions, and clears only after three checks in a row don't. Any check in between that agrees with the current state resets the count to 0.

This adds a delay of about **(checks − 1) × polling interval**:

| Checks in a row | Every 5 min | Every 10 min | Every 15 min |
|---|---|---|---|
| 1 (default) | Immediately | Immediately | Immediately |
| 2 | ~5 min | ~10 min | ~15 min |
| 3 | ~10 min | ~20 min | ~30 min |

### Which to use

- **Deadband** handles a *number* hovering around the threshold (31.8 °F → 32.3 °F → 31.9 °F).
- **Checks in a row** handles *brief blips* of any kind, including a single stray "light snow" report.
- They can be used together. A good starting point for heated mats: deadband 2 °F, 2 checks in a row.

---

## Notification placeholders

Use these in the triggered or cleared message:

| Placeholder | Value |
|---|---|
| `%rule%` | Rule name |
| `%city%` | Location name from OpenWeather |
| `%condition%` | Main weather group (Rain, Snow, Clear...) |
| `%description%` | Detailed description (light snow, freezing rain...) |
| `%ice%` | Ice status (Freezing rain, Sleet..., or None) |
| `%temp%` `%feels_like%` | Temperatures |
| `%humidity%` `%clouds%` | Percentages |
| `%wind_speed%` `%wind_gust%` | Wind |
| `%rain_1h%` `%snow_1h%` `%precip_1h%` | Precipitation in the last hour |
| `%pressure%` `%visibility%` | Pressure and visibility |

Example:

```
%rule%: %description%, %temp%°, gusts %wind_gust% mph, ice: %ice%
```

---

## Example rules

### Heated deck mats for snow and ice

- Conditions: 1
  - **Weather condition** is one of: Snow (any kind), Freezing rain, Sleet / ice pellets, Rain and snow mix, Icing risk
- Checks in a row: 2
- Turn these ON: Deck Heaters
- When the conditions clear: Restore
- Wait before running the clear actions: 60 minutes (keeps melting after the storm ends)
- Notification: `%rule%: %description%, %temp%° — deck heaters on`

### Freezing rain alert

- **Ice / freezing precipitation** is detected: Freezing rain, Icing risk
- Notification: `Freezing rain at %city%: %temp%°. Watch the walkways.`

### High wind

- **Wind gust** is above 35 mph
- Deadband: 5
- Turn these OFF: patio umbrella motor, outdoor fan
- Notification: `High wind: gusts %wind_gust% mph`

### Cold and windy (two conditions, ALL)

- Conditions: 2, ALL
  - **Feels-like temperature** is at or below 10 °F
  - **Wind speed** is above 15 mph
- Turn these ON: garage heater
- When the conditions clear: Reverse

---

## Status and testing

On each rule page, the **Status** section shows:

- Whether the rule is active, clear, or waiting out a clear delay (and when the clear actions will run)
- The current values for the rule's conditions
- Whether the conditions are met right now

Buttons:

| Button | What it does |
|---|---|
| **Run the trigger actions now (test)** | Runs the rule's trigger actions immediately, ignoring the weather and checks in a row. It doesn't change the rule's status, and the devices aren't switched back afterwards. |
| **Reset rule status to clear** | Marks the rule as clear without running any actions, and cancels a pending delayed clear. |
| **Delete this rule** | Removes the rule and its settings. |

**Pause all rules** (main page, **Options**): the weather is still checked, but no rules run.

---

## Logging and activity history

### Logging

The **Logging** section on the main page controls what the app writes to Hubitat's **Logs** page. Each type has its own switch:

| Switch | Default | What it logs |
|---|---|---|
| **Log weather checks** | Off | One summary line per weather reading, for example `Weather check: Light snow, 30.4 °F (feels 24.1 °F), wind 8.1 gust 14.0 mph, humidity 92%, ice: Icing risk` |
| **Log triggers** | On | Rules triggering and clearing (with the values that caused it), checks-in-a-row progress (`trigger seen on 1 of 2 checks in a row`), clear delays scheduled, finished or cancelled, and rules being reset or deleted |
| **Log actions** | On | Every device command (`Deck Heaters → on`, `→ off`, `→ level 50%`), what happens when a rule clears (marked `(reverse)` or `(restore)`), and every notification with its text. Test runs are marked `(test)`. |
| **Enable debug logging** | Off | Extra technical detail for troubleshooting. Turns itself off after 30 minutes. |

Errors, such as a failed weather request or a missing API key, are always logged as warnings.

With weather checks every 5 minutes, **Log weather checks** adds 288 lines a day, so leave it off unless you're testing.

### Activity history

Turn on **Keep an activity history in the app** to record events inside the app, so you can see what happened without searching Hubitat's logs.

| Setting | What it does |
|---|---|
| **Entries to keep** | 25, 50 (default), 100 or 200. The oldest entries drop off. |
| **Record triggers** | On by default |
| **Record actions** | On by default |
| **Record weather checks** | Off by default. Uses up entries quickly. |

Click **View activity history** to see the list, newest first, with the time and a colour for each type: grey for weather, blue for triggers, green for actions and red for errors. Errors are always recorded. **Clear history** empties the list.

The history switches are separate from the logging switches, so you can, for example, keep weather checks in the history without filling up Hubitat's logs. Turning **Keep an activity history** off deletes the stored history when you click **Done**.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| "No weather data yet" | Enter the API key, click **Done**, reopen the app, then click **Check weather now**. |
| HTTP 401 error | The API key is wrong or not active yet. New keys can take up to 2 hours. |
| HTTP 429 error | Too many requests on that key. Use a longer polling interval or a separate key. |
| No location available | Set the hub location in **Settings → Location**, or turn off **Use the hub's location** and enter latitude/longitude. |
| Rule never triggers | Open the rule and check **Status**: the current values and "Conditions met right now". Check that the rule is enabled and the current mode isn't excluded. |
| Rule triggers but devices don't change | Click **Run the trigger actions now (test)**. If devices still don't respond, check the devices themselves in Hubitat. |
| Detailed conditions don't match after updating | Click **Check weather now**; the condition codes are stored starting with the next reading. |
| Devices switch back and forth | Add a deadband and/or raise checks in a row. |
| Devices switch back too soon after a storm | Set **Wait this many minutes before running the clear actions**. |

Turn on **Log weather checks** and **Log triggers** (or the activity history) to see each reading and why a rule did or didn't change. For more detail, turn on debug logging and check **Logs**.

---

## Limitations

- Uses **current conditions** only, not forecasts. Actions run once the weather is happening, not ahead of it.
- OpenWeather data is modelled for your coordinates and can differ from what you see outside.
- Rain and snow amounts only cover the last hour, and OpenWeather leaves them out when none is reported.
- Ice detection is based on reported conditions and temperature, not on actual surface ice.

---

## Repository layout and older versions

| Path | What it is |
|---|---|
| [`OpenWeather_Automations.groovy`](OpenWeather_Automations.groovy) | The current version of the app. Always install this one. |
| [`README.md`](README.md) | This guide. |
| [`archive/`](archive) | Previous versions of the app, kept for reference or rollback. See [`archive/README.md`](archive/README.md). |

Archived versions:

| File | Version |
|---|---|
| [`archive/OpenWeather_Automations_v1.3.0.groovy`](archive/OpenWeather_Automations_v1.3.0.groovy) | 1.3.0 |
| [`archive/OpenWeather_Automations_v1.2.0.groovy`](archive/OpenWeather_Automations_v1.2.0.groovy) | 1.2.0 |

Versions 1.0.0 and 1.1.0 were released before this repository was created and aren't archived. To roll back, paste an archived file over the code in **Apps Code**, click **Save**, then open the app and click **Done**. Settings added in newer versions are ignored by older ones.

---

## Version history

### 1.4.0 (2026-12-14): Logging options and activity history
- Separate logging switches for **weather checks**, **triggers** and **actions**, replacing the single **Log rule activity** switch
- Weather checks log one summary line per reading
- Triggers log triggering, clearing, checks-in-a-row progress, clear delays, and rule resets and deletions
- Actions log every device command and notification; test runs are marked `(test)`
- Optional **activity history** page in the app (25–200 entries, newest first, colour-coded, with **Clear history**)
- Errors are always logged and recorded in the history

### 1.3.0 (2026-12-14): Delay after conditions clear
- New per-rule **Wait this many minutes before running the clear actions** setting (0 = right away)
- If the conditions return during the wait, the pending clear is cancelled and devices are left as they are (no repeat trigger actions or notification)
- Rule status shows **◐ clearing at** *time* while waiting
- Pending clears are rescheduled when you click **Done**
- **Reset** and **Delete** cancel a pending clear

### 1.2.0 (2026-12-14): Detailed weather conditions
- **Weather condition** list now includes specific types using OpenWeather condition codes:
  - Rain: light, moderate, heavy, showers
  - Snow: light snow, snow, heavy snow (snow showers included)
  - Freezing rain (511), Sleet / ice pellets (611–613), Rain and snow mix (615–616)
- Added **Icing risk** and **Any ice** to the condition list
- Rule descriptions show friendly condition names
- Rule status shows the detailed description (for example "light snow")
- Existing rules using the broad groups (Rain, Snow...) still work

### 1.1.0 (2026-12-14): Ice / freezing precipitation checks
- New **Ice / freezing precipitation** weather value: Freezing rain, Sleet / ice pellets, Rain and snow mix, Icing risk
- Icing risk = rain, drizzle, sleet or freezing rain at or below the freezing temperature
- New **Freezing temperature** setting (default 32 °F / 0 °C)
- Ice status added to the current-weather table
- New `%ice%` notification placeholder
- Weather condition codes are now stored with each reading

### 1.0.0 (2026-12-14): Initial release
- Polls the OpenWeather Current Weather API every 5/10/15/30/60 minutes using the hub location or a custom latitude/longitude
- Imperial or metric units
- Unlimited rules, each with up to 4 conditions (ALL / ANY)
- Actions: switches on, switches off, dimmer level, notifications with placeholders
- On clear: do nothing, reverse, or restore previous device states
- Deadband and checks in a row to prevent flapping
- Mode restrictions and enable/disable per rule
- Per-rule status, test, reset and delete buttons
- Current-weather table, **Check weather now** button
- Pause all rules, info and debug logging (debug turns off after 30 minutes)
