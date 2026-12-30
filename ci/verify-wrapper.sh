#!/usr/bin/env bash
set -euo pipefail

# https://gradle.org/release-checksums/#8.10.2
cd gradle/wrapper
echo '2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046  gradle-wrapper.jar' | sha256sum -c -
grep -Fxq 'distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip' gradle-wrapper.properties
grep -Fxq 'distributionSha256Sum=31c55713e40233a8303827ceb42ca48a47267a0ad4bab9177123121e71524c26' gradle-wrapper.properties
test "$(grep -Ec '^[[:space:]]*distribution(Url|Sha256Sum)' gradle-wrapper.properties)" = 2
