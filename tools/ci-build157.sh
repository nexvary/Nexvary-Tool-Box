#!/usr/bin/env bash
# Use Google's Maven Central mirror only if the hosted runner hits a download limit.
set -euo pipefail
log="${RUNNER_TEMP:?}/gradle-attempt.log"
if ./gradlew --no-daemon "$@" 2>&1 | tee "$log"; then exit 0; fi
grep -Eq 'Received status code (429|5[0-9][0-9])|Too Many Requests|Read timed out' "$log" || exit 1
if grep -Eq 'repo.maven.apache.org/.*429' "$log"; then
  echo 'Central throttled the runner. Switching Central to the Google mirror for this job.'
  dir="${GRADLE_USER_HOME:-$HOME/.gradle}/init.d"
  mkdir -p "$dir"
  cat >"$dir/central157.gradle" <<'GRADLE'
settingsEvaluated { settings ->
    [settings.pluginManagement.repositories, settings.dependencyResolutionManagement.repositories].each { sources ->
        sources.withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository).each { repo ->
            if (repo.url.host == 'repo.maven.apache.org') {
                repo.url = URI.create('https://maven-central.storage-download.googleapis.com/maven2/')
            }
        }
    }
}
GRADLE
fi
sleep 15
./gradlew --no-daemon "$@"
