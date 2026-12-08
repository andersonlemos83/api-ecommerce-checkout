#!/usr/bin/env bash
set -euo pipefail
mvn -B -pl core test -Dmaven.test.redirectTestOutputToFile=true
