#!/usr/bin/env bash
# Turns Gradle errors into GitHub annotations. Annotations are readable on the run page
# (and through the public API) without opening or downloading the full log.
set -u

escape() { sed -e 's/%/%25/g' -e 's/\r//g' | awk '{printf "%s%%0A", $0}'; }

for log in "$@"; do
  [ -f "$log" ] || continue

  # Kotlin compiler errors: "e: file:///path/File.kt:12:3 message"
  grep -E '^e: ' "$log" | sort -u | head -8 | while IFS= read -r line; do
    file=$(echo "$line" | sed -nE 's#^e: file://([^:]+):([0-9]+):([0-9]+) .*#\1#p')
    num=$(echo "$line" | sed -nE 's#^e: file://([^:]+):([0-9]+):([0-9]+) .*#\2#p')
    rel=${file#"${GITHUB_WORKSPACE:-}/"}
    echo "::error file=${rel},line=${num:-1}::$(echo "$line" | escape)"
  done

  # If the tests were cut off, one of the last to start is probably stuck.
  if grep -q ' STARTED$' "$log" && ! grep -qE 'BUILD (SUCCESSFUL|FAILED)|FAILURE: Build failed' "$log"; then
    echo "::error title=The tests ran out of time. The last ones to start were::$(grep ' STARTED$' "$log" | tail -3 | escape)"
  fi

  # Where each failed test had got to. Library code often fills the part of the stack trace
  # shown below, which hides the line of our own test.
  where=$(awk '
    { sub(/\r$/, "") }
    / FAILED$/ { print; left = 200; next }
    / (STARTED|PASSED|SKIPPED)$/ { left = 0 }
    left > 0 { left--; if ($0 ~ /at com\.devinetech\.mizu\./) print }
  ' "$log" | grep -v '^> Task' | cut -c1-200 | awk '!seen[$0]++' | head -60)
  if [ -n "$where" ]; then
    echo "::error title=Where the tests failed::$(echo "$where" | escape)"
  fi

  # Everything else worth reading, as one annotation.
  summary=$(
    { grep -E '^e: ' "$log" | sort -u | head -40
      grep -E 'error:|AAPT:|ERROR:' "$log" | sort -u | head -20
      grep -A14 -E ' FAILED$' "$log" | grep -vE '^> Task' | head -90
      grep -A8 -E '^\* What went wrong' "$log" | head -24
    } | cut -c1-260 | head -150
  )
  if [ -n "$summary" ]; then
    echo "::error title=Summary of ${log}::$(echo "$summary" | escape)"
  fi
done
exit 0
