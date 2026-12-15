#!/bin/sh
# Once per clone of this repository (git copies neither hooks nor config): graphify on the PATH (the pip package is
# graphifyy; put in with uv if there is one, else with pip), the pre-commit hook that keeps graphify-out/graph.json up to
# date (.githooks), and the merge driver that joins two branches' graphs without a conflict.
set -e
cd "$(dirname "$0")/.."
if ! command -v graphify >/dev/null 2>&1; then
    if command -v uv >/dev/null 2>&1; then
        uv tool install graphifyy
    else
        py=$(command -v python3 || command -v python)
        "$py" -m pip install --user graphifyy
    fi
fi
git config core.hooksPath .githooks
git config merge.graphify.driver "graphify merge-driver %O %A %B"
echo "graphify $(graphify --version 2>/dev/null | head -n 1 | sed 's/^graphify //'): hooks in .githooks, merge driver for graphify-out/graph.json set"
