#!/usr/bin/env bash
# Usage: benchmarks/run.sh <label> [runs]. Needs JAVA_HOME with JDK 21.
# Writes benchmarks/raw/<label>-<run>.txt; each run is one pass for time/memory and one for coroutine counts.
set -e
cd "$(dirname "$0")/.."
label=$1
runs=${2:-3}
rm -f benchmarks/raw/"$label"-*.txt
for i in $(seq 1 "$runs"); do
    ./gradlew :presenter:jvmTest -Pbenchmark="$label-$i" --console=plain -q
    ./gradlew :presenter:jvmTest -Pbenchmark="$label-$i" -Pprobes --console=plain -q
done
