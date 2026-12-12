#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
javac --add-modules jdk.httpserver -d "$tmp" src/tech/mrnothing/walletpreview/ReadOnlyBalances.java tests/ReadOnlyBalancesTest.java
java --add-modules jdk.httpserver -cp "$tmp" tech.mrnothing.walletpreview.ReadOnlyBalancesTest
