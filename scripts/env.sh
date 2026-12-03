#!/usr/bin/env bash
# Sourced by Make recipes. Prefer explicit JAVA_HOME, then the installed local Temurin.
set -eu
if ! command -v java >/dev/null 2>&1 && [ -z "${JAVA_HOME:-}" ]; then
  candidate="$HOME/.local/share/jdks/jdk-21.0.12.1+1"
  if [ -x "$candidate/bin/java" ]; then export JAVA_HOME="$candidate"; fi
fi
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
export MAVEN_OPTS="${MAVEN_OPTS:--Xmx512m}"
