"""Run the benchmarks and compare two runs. See benchmarks/README.md.

    python benchmarks/bench.py run <label> [--runs 3]
    python benchmarks/bench.py compare <label-before> <label-after>
"""
import argparse
import glob
import os
import re
import statistics
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RAW = ROOT / "benchmarks" / "raw"
# For these a bigger number is better; for everything else smaller is better.
HIGHER_IS_BETTER = {"autopilot.reachedGoal"}
# Smaller differences are not marked.
MIN_CHANGE = 0.03


def java_env():
    """Uses JAVA_HOME, or the JDK 21 that Gradle has downloaded earlier."""
    env = dict(os.environ)
    if not env.get("JAVA_HOME"):
        found = [p for p in glob.glob(str(Path.home() / ".gradle" / "jdks" / "*-21-*")) if os.path.isdir(p)]
        if found:
            env["JAVA_HOME"] = sorted(found)[-1]
    return env


def result_files(label):
    """Exactly <label>-<run>.txt, so that "astar" does not pick up the files of "astar-2"."""
    name = re.compile(re.escape(label) + r"-\d+\.txt")
    return sorted(file for file in RAW.glob("*.txt") if name.fullmatch(file.name))


def run(label, runs):
    for old in result_files(label):
        old.unlink()
    gradlew = str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew"))
    env = java_env()
    for i in range(1, runs + 1):
        # One pass for time and memory, one for coroutine counts: the probes distort the former.
        for extra in ([], ["-Pprobes"]):
            print(f"run {i}/{runs} {'(coroutines)' if extra else '(time and memory)'}", flush=True)
            command = [gradlew, ":presenter:jvmTest", f"-Pbenchmark={label}-{i}", "--console=plain", "-q", *extra]
            result = subprocess.run(command, cwd=ROOT, env=env, capture_output=True, text=True, errors="replace")
            if result.returncode:
                sys.exit(result.stdout[-4000:] + result.stderr[-4000:])
    print(f"done: benchmarks/raw/{label}-*.txt")


def load(label):
    values = {}
    files = result_files(label)
    if not files:
        sys.exit(f"no results for '{label}' in {RAW}")
    for file in files:
        for line in file.read_text().splitlines():
            key, value = line.split("=")
            values.setdefault(key, []).append(float(value))
    return values


def compare(before_label, after_label):
    before, after = load(before_label), load(after_label)
    print(f"| Metric | {before_label} | {after_label} | Change | |")
    print("|---|---|---|---|---|")
    for key in sorted(set(before) | set(after)):
        if key not in before or key not in after:
            print(f"| {key} | {'-' if key not in before else ''} | {'-' if key not in after else ''} | | missing |")
            continue
        old, new = statistics.median(before[key]), statistics.median(after[key])
        change = f"{(new - old) / old:+.0%}" if old else ("0%" if new == old else "new")
        # Overlapping ranges mean the difference may be just noise.
        overlap = min(after[key]) <= max(before[key]) and min(before[key]) <= max(after[key])
        small = old and abs(new - old) / old < MIN_CHANGE
        if overlap or small:
            verdict = ""
        else:
            verdict = "better" if (new < old) != (key in HIGHER_IS_BETTER) else "WORSE"
        print(f"| {key} | {old:.4g} | {new:.4g} | {change} | {verdict} |")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    run_parser = commands.add_parser("run")
    run_parser.add_argument("label")
    run_parser.add_argument("--runs", type=int, default=3)
    compare_parser = commands.add_parser("compare")
    compare_parser.add_argument("before")
    compare_parser.add_argument("after")
    args = parser.parse_args()
    if args.command == "run":
        run(args.label, args.runs)
    else:
        compare(args.before, args.after)


if __name__ == "__main__":
    main()
