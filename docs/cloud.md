# Publish to QALIPSIS Cloud

Once you have a working scenario locally, you can push it to
[QALIPSIS Cloud](https://app.qalipsis.io/) so it can be executed from the web UI.

## 1. Create an API token

1. Open <https://app.qalipsis.io/>, then **Settings → API Tokens** in the left sidebar.
2. Click **Generate new token** to open the drawer.
3. Grant at least these permissions:
   - `write:scenario`
   - `read:scenario`
4. Click **Generate** and **copy the token immediately** — it won't be shown again.

## 2. Configure the project

The token goes into the `gradle.properties` of your **Gradle user home**, outside of the
project, so that it can never be committed:

- Linux and macOS: `~/.gradle/gradle.properties`
- Windows: `%USERPROFILE%\.gradle\gradle.properties` (for example
  `C:\Users\<you>\.gradle\gradle.properties`)

Do **not** put it into the `gradle.properties` of this project, which is committed.

Run the command of your system, after replacing `<your-api-key>` with your token. It creates the
folder if it does not exist and appends the property, with comments explaining it, at the end of the
file (the file is created if needed, and its existing content is kept).

**Linux and macOS**

```bash
mkdir -p ~/.gradle
cat >> ~/.gradle/gradle.properties <<'EOF'

# QALIPSIS Cloud: API key of the Gradle plugin io.qalipsis.cloud, to deploy your scenarios.
# Keep it secret and never commit it. Manage your keys on https://app.qalipsis.io/tokens
qalipsis.cloud.registry.token=<your-api-key>
EOF
```

**Windows (PowerShell)**

```powershell
New-Item -ItemType Directory -Force "$env:USERPROFILE\.gradle" | Out-Null
Add-Content -Encoding ASCII -Path "$env:USERPROFILE\.gradle\gradle.properties" -Value @(
  ''
  '# QALIPSIS Cloud: API key of the Gradle plugin io.qalipsis.cloud, to deploy your scenarios.'
  '# Keep it secret and never commit it. Manage your keys on https://app.qalipsis.io/tokens'
  'qalipsis.cloud.registry.token=<your-api-key>'
)
```

**Windows (Command Prompt)**: keep the `^` before `<` and `>` if you leave the placeholder, remove
them with it when you paste your token.

```bat
if not exist "%USERPROFILE%\.gradle" mkdir "%USERPROFILE%\.gradle"
(
echo.
echo # QALIPSIS Cloud: API key of the Gradle plugin io.qalipsis.cloud, to deploy your scenarios.
echo # Keep it secret and never commit it. Manage your keys on https://app.qalipsis.io/tokens
echo qalipsis.cloud.registry.token=^<your-api-key^>
) >> "%USERPROFILE%\.gradle\gradle.properties"
```

Set the token **before** enabling the plugin: the plugin cannot be applied without it. In CI, pass it
as a Gradle option instead (see [CI publication](#ci-publication)).

## 3. Enable the Gradle plugin

In `build.gradle.kts`, uncomment the cloud plugin:

```kotlin
plugins {
    alias(libs.plugins.qalipsis.bootstrap)
    alias(libs.plugins.qalipsis.cloud)   // <-- uncomment me
    // ...
}
```

## 4. Publish

```bash
./gradlew qalipsisPublish
```

The command takes seconds to a couple of minutes. On success, your scenarios appear in the
QALIPSIS Cloud UI when you create a new campaign.

## CI publication

For CI, expose the token as a secret named `QALIPSIS_CLOUD_TOKEN` and pass it to Gradle:

```bash
./gradlew qalipsisPublish -Pqalipsis.cloud.registry.token=$QALIPSIS_CLOUD_TOKEN
```

The provided `.github/workflows/release.yml` does exactly this on tag push when the secret is set.
 is executed