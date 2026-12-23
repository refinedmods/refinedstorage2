#!/usr/bin/env bash
# Runs a selection of the NeoForge gametests and prints a short summary.
#
# Usage: run-gametests.sh [selector]
#   selector  Test instance ID selector with wildcards, e.g. 'refinedstorage:importer_*'.
#             A bare name gets the 'refinedstorage:' namespace. Omit it to run every gametest.
#
# - A new test is skipped on its first run, because its test instance JSON is only written during
#   that run. When a run writes new test instance JSONs, it is repeated once.
# - Writes the full log and a JUnit-like report to a temporary directory, printed at the end.
set -uo pipefail

repo="$(cd "$(dirname "$0")/../../../.." && pwd)"
selector="${1:-}"
if [[ -n "$selector" && "$selector" != *:* ]]; then
    selector="refinedstorage:$selector"
fi

out="$(mktemp -d "${TMPDIR:-/tmp}/gametests.XXXXXX")"

run() {
    local args="net.neoforged.fml.startup.GameTestServer --report $out/report.xml"
    if [[ -n "$selector" ]]; then
        args="$args --tests $selector"
    fi
    rm -f "$out/report.xml"
    (cd "$repo" && ./gradlew :refinedstorage-neoforge:runGameTestServer --args="$args" > "$out/log.txt" 2>&1)
}

instances="$repo/refinedstorage-neoforge/src/test/resources/data/refinedstorage/test_instance"
count_instances() {
    find "$instances" -name '*.json' | wc -l | tr -d ' '
}

before=$(count_instances)
run
status=$?
if [[ $(count_instances) -gt $before ]]; then
    echo "New tests were registered; repeating the run so they run too."
    run
    status=$?
fi

grep -E "required tests (passed|failed)|found no tests|GameTestServer\]: +- |Exception in thread|Failed to start FML|^\s+- Mod " "$out/log.txt" | sed -E 's/^\[[^]]*\] \[[^]]*\] \[[^]]*\]: //' | awk '!seen[$0]++'
if [[ -f "$out/report.xml" ]]; then
    count=$(grep -o "<testcase " "$out/report.xml" | wc -l | tr -d ' ')
    echo "Tests run: $count"
fi
echo "Log: $out/log.txt"
echo "Report: $out/report.xml"
exit $status
