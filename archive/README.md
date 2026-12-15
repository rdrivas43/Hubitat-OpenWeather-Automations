# Archived versions

Older releases of OpenWeather Automations, kept for reference or rollback. The current version is always [`OpenWeather_Automations.groovy`](../OpenWeather_Automations.groovy) in the main folder.

| File | Version | Date | Notes |
|---|---|---|---|
| [`OpenWeather_Automations_v1.2.0.groovy`](OpenWeather_Automations_v1.2.0.groovy) | 1.2.0 | 2026-12-14 | Detailed weather conditions (light/heavy snow, sleet, freezing rain, ice) |

Each release is also tagged in git (`v1.2.0`, `v1.3.0`, ...), so you can browse or download any version from the repository's **Tags** page.

## Rolling back

1. Open the archived file you want and copy its contents.
2. In Hubitat, go to **Apps Code**, open **OpenWeather Automations**, replace the code and click **Save**.
3. Open the app and click **Done**.

Settings from newer versions that the older version doesn't know about are ignored.

See the [version history](../README.md#version-history) for what changed in each release.
