#!/usr/bin/env bash
# FEEDBACK SPEC 1.0.0 gate for the JetBrains host. The Kotlin suite is the
# source of truth (URL builders, red line, version stamp, 38 bundles, wiring),
# so the npm-level script simply runs that class.
set -euo pipefail
cd "$(dirname "$0")/../.."
GRADLE="${GRADLE_BIN:-/root/apps/gradle/gradle-8.7/bin/gradle}"
if [ -x "$GRADLE" ]; then
  "$GRADLE" test --tests 'dev.seigwen.dualtran.DualTranFeedbackTest' --console=plain -q
else
  ./gradlew test --tests 'dev.seigwen.dualtran.DualTranFeedbackTest' --console=plain -q
fi
