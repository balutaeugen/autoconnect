# AutoConnect

AutoConnect is a lightweight client-side Fabric mod that automatically joins a saved multiplayer server when you open the Multiplayer screen.

It is useful if you usually play on the same server and want to skip opening the server list, selecting the server, and pressing Join every time. The server address can be set manually, or updated automatically when you join a server from the normal multiplayer list.

AutoConnect only changes the client-side connection flow. It does not bypass authentication, whitelists, bans, player limits, server rules, or any other server-side restriction.

## Features

- Automatically connects after you open the Multiplayer screen
- Saves the last server you joined manually
- Lets you manually edit the saved server address
- Can use or clear the last connected server from the config screen
- Optional retry-on-failure behavior
- Configurable retry count, retry delay, and fixed, linear, or exponential retry backoff
- Intelligent retry classification for temporary failures and server restrictions
- Asynchronous server availability checks after offline failures
- Named server profiles with optional per-server retry settings
- Optional automatic selection of the last manually joined server
- Adds a Reconnect button to failed connection screens
- Client-side only
- Supports Fabric

## Settings

| Setting | Description | Default |
| --- | --- | --- |
| Enabled | Turns AutoConnect on or off. When enabled, opening Multiplayer starts one automatic connection attempt if a server is configured. | `true` |
| Server Address | The server AutoConnect should join. If this is empty, AutoConnect can use the last connected server when one has been remembered. | Empty |
| Retry on Failure | Allows AutoConnect to retry after a failed connection. | `false` |
| Retry Count | Number of retry attempts after the first failed connection. | `0` |
| Automatic Retry Timeout (in seconds) | Initial delay before an automatic retry. `0` retries immediately. | `3` |
| Intelligent Retry | Stop on recognized permanent failures, such as bans or invalid sessions. | `true` |
| Check Server Availability | Probe server-list status after an offline failure before retrying. | `true` |
| Retry Unrecognized Failures | Allow retries when the disconnect reason cannot be classified. | `false` |
| Retry Backoff | Fixed, linear, or exponential delay between retries. | Fixed |
| Maximum Retry Delay | Upper limit on the retry delay (at least the initial delay). | 300 seconds |
| Follow Manual Server Joins | Select manually joined servers as the default. | `true` |

## Server Profiles

Open the configuration screen, add an address in **Server Profiles**, save, and reopen the screen to edit its profile. Each profile has a name and can inherit global retry settings or override the retry count, delay, and backoff. Enter a profile's address in **Connection → Server Address** to select it as the default; disable Follow Manual Server Joins to keep that selection. Manual joins are remembered as profiles. Existing configuration files are migrated automatically without losing the saved address or retry settings.

## Availability Checks

After a recognized offline failure, AutoConnect checks the server using Minecraft's normal status protocol and DNS/SRV resolution. Status checks do not count as login attempts. The client waits for a response and tries again at five-second intervals, with at most three probes per scheduled retry. If no response is received, a normal retry is attempted so that servers with status queries disabled still work. Leaving the disconnect screen cancels pending retries and probes.

## Disconnect Screen

When AutoConnect is configured, failed connection screens include a **Reconnect** button next to **Back to Server List**.

If retries are enabled and another retry is available, the disconnect screen also shows a countdown before the next automatic retry.

## Configuration

AutoConnect can be configured in-game through Mod Menu when Mod Menu and Cloth Config are installed.

The config file can also be edited directly:

```text
config/autoconnect.json
```

## Compatibility

<!-- autoconnect:compatibility:start -->
AutoConnect supports Minecraft `26.2`, `26.3`, `26.4`, `26.4.1`.

- Fabric: `26.2`, `26.3`, `26.4`, `26.4.1`
<!-- autoconnect:compatibility:end -->

Current releases support Fabric only. Minecraft 26.1.x, Forge, NeoForge, and Quilt are no longer supported.

## Downloads

- Modrinth: https://modrinth.com/mod/auto-connect
- CurseForge: https://www.curseforge.com/minecraft/mc-mods/auto-connect

## Optional Dependencies

Install Mod Menu and Cloth Config to access the in-game configuration screen.

AutoConnect does not require Fabric API.

## Project Layout

```text
src/common/      Shared AutoConnect logic and config code
src/fabric/      Fabric entrypoints, metadata, and integration code
versions/        Fabric Stonecutter projects
publish/         Generated upload jars, ignored by Git
```

## Building

This project uses Gradle, Stonecutter, and Java 25.

Build every release jar and collect uploadable files in `publish/`:

```sh
gradle preparePublishArtifacts
```

The generated release jars are named with the loader first, then the mod version, then the Minecraft target:

```text
<!-- autoconnect:artifact-examples:start -->
autoconnect-fabric-26.12.1-26.2.jar
autoconnect-fabric-26.12.1-26.3.jar
autoconnect-fabric-26.12.1-26.4.jar
<!-- autoconnect:artifact-examples:end -->
```

## Local Testing

Launch Fabric for a supported Minecraft version:

```sh
gradle launchFabric26_4
```

Build and launch from a specific subproject:

```sh
gradle :fabric-26.4:buildJarAndRunClient
```

Print the configured Minecraft dependency matrix:

```sh
gradle printMinecraftVersionMatrix
```

## Publishing

Player-facing platform descriptions live in:

- `MODRINTH.md`
- `CURSEFORGE.md`

GitHub Actions includes a manual `Publish` workflow. It builds the release jars, writes the provided changelog, and can publish to Modrinth, CurseForge, and GitHub Releases.

The `Publish Dry Run` workflow builds the publish artifacts and validates Modrinth and CurseForge metadata without uploading.

Required repository secrets:

- `MODRINTH_TOKEN`
- `CURSEFORGE_TOKEN`

The current publishing targets are:

- Modrinth project `HwkBvmkg`
- CurseForge project `1580976`

Developer notes for adding Minecraft versions live in `docs/adding-minecraft-version.md`.

## Ignored Files

Build outputs, run folders, local IDE files, generated caches, logs, crash reports, `publish/`, and the decompiled helper `net/` folder are ignored by Git.
