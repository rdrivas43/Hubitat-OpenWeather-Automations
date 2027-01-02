# Archived versions

Older releases of OpenWeather Automations, kept for reference or rollback. The current version is always [`OpenWeather_Automations.groovy`](../OpenWeather_Automations.groovy) in the main folder.

| File | Version | Date | Notes |
|---|---|---|---|
| [`OpenWeather_Automations_v2.2.1.groovy`](OpenWeather_Automations_v2.2.1.groovy) | 2.2.1 | 2026-12-27 | Namespace, retry and dark mode |
| [`OpenWeather_Automations_v2.2.0.groovy`](OpenWeather_Automations_v2.2.0.groovy) | 2.2.0 | 2026-12-21 | Reliability fixes (last version using the `rdrivas43` namespace) |
| [`OpenWeather_Automations_v2.1.0.groovy`](OpenWeather_Automations_v2.1.0.groovy) | 2.1.0 | 2026-12-21 | Any condition triggers (last version with one deadband per rule) |
| [`OpenWeather_Automations_v2.0.0.groovy`](OpenWeather_Automations_v2.0.0.groovy) | 2.0.0 | 2026-12-14 | One Call API 4.0 (last version with Number of conditions and ALL / ANY) |
| [`OpenWeather_Automations_v1.4.0.groovy`](OpenWeather_Automations_v1.4.0.groovy) | 1.4.0 | 2026-12-14 | Logging options and activity history (last version using only the Current Weather 2.5 API) |
| [`OpenWeather_Automations_v1.3.0.groovy`](OpenWeather_Automations_v1.3.0.groovy) | 1.3.0 | 2026-12-14 | Delay after conditions clear |
| [`OpenWeather_Automations_v1.2.0.groovy`](OpenWeather_Automations_v1.2.0.groovy) | 1.2.0 | 2026-12-14 | Detailed weather conditions (light/heavy snow, sleet, freezing rain, ice) |

Versions 1.0.0 and 1.1.0 were released before this repository was created and aren't archived. You can also see every change in the repository's commit history.

## Rolling back

1. Open the archived file you want and copy its contents.
2. In Hubitat, go to **Apps Code**, open **OpenWeather Automations**, replace the code and click **Save**.
3. Open the app and click **Done**.

Settings from newer versions that the older version doesn't know about are ignored. Going back to 2.1.0 or older, set each rule's deadband again, because 2.2.0 moves it to each condition.

See the [version history](../README.md#version-history) for what changed in each release.
