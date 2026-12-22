"""Counts the tests in a directory of JUnit XML files, for the log and the summary page of a workflow run."""

import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

name, directory = sys.argv[1:]
tests = failed = skipped = 0
failures = []
for path in Path(directory).rglob("*.xml"):
    root = ET.parse(path).getroot()
    for case in root.iter("testcase"):
        tests += 1
        if case.find("skipped") is not None:
            skipped += 1
        for problem in [*case.iter("failure"), *case.iter("error")]:
            failed += 1
            reason = (problem.get("message") or problem.text or "").strip().splitlines()
            failures.append(f"{case.get('classname')}.{case.get('name')}: {reason[0] if reason else ''}")
            break

lines = [f"**{name}**: {tests} tests, {tests - failed - skipped} passed, {failed} failed, {skipped} skipped"]
lines += [f"- `{failure}`" for failure in failures]
print("\n".join(lines))
if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
    with open(summary, "a", encoding="utf-8") as file:
        file.write("\n".join(lines) + "\n\n")
if tests == 0:
    sys.exit("No test results found")
