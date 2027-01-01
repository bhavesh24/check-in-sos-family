#!/bin/sh
# PreToolUse hook (Bash): block `git commit` and `git push` on develop or main.
# The branch checked is that of the folder each git command runs in: it follows `cd` and `git -C`.
# Both branches are also protected on GitHub; work on feature/<name> or fix/<name> and open a PR.
# Exit 2 blocks the tool call and shows stderr to Claude.

exec python3 -c '
import json, os, re, shlex, subprocess, sys

PROTECTED = {"main", "develop"}

try:
    data = json.load(sys.stdin)
except ValueError:
    sys.exit(0)
command = (data.get("tool_input") or {}).get("command") or ""
cwd = os.path.realpath(data.get("cwd") or os.getcwd())

def block(reason):
    sys.stderr.write(
        "Blocked: " + reason + ". develop and main are protected; commit and push on a "
        "feature/<name> or fix/<name> branch and open a PR into develop.\n")
    sys.exit(2)

def branch_of(ref):
    ref = ref.lstrip("+")
    if ":" in ref:
        ref = ref.split(":", 1)[1]
    return re.sub(r"^refs/heads/", "", ref)

def current_branch(directory):
    try:
        return subprocess.run(
            ["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=directory,
            capture_output=True, text=True, timeout=5).stdout.strip()
    except Exception:
        return ""

# Plain NAME=value assignments seen so far, so that `D=/repo; git -C $D push` resolves.
variables = dict(os.environ)

def resolve(path, base):
    """The folder `path` names from `base`, or `base` if it cannot be worked out."""
    path = re.sub(r"\$(?:\{(\w+)\}|(\w+))",
                  lambda m: variables.get(m.group(1) or m.group(2), m.group(0)), path)
    target = os.path.realpath(os.path.join(base, os.path.expanduser(path)))
    return target if os.path.isdir(target) else base

# Branch switched to earlier in this same command, keyed by directory.
switched = {}

def branch_in(directory):
    return switched.get(directory) or current_branch(directory)

here = cwd  # follows `cd`
for segment in re.split(r"&&|\|\||;|\||\n", command):
    try:
        words = shlex.split(segment)
    except ValueError:
        words = segment.split()
    while words and words[0] in ("(", "{"):
        words.pop(0)
    if words:
        words[0] = words[0].lstrip("(")
    if words and words[0] == "export":
        words.pop(0)
    while words and ("=" in words[0] and not words[0].startswith("-")):
        name, value = words.pop(0).split("=", 1)  # leading VAR=value assignments
        variables[name] = value
    if words and words[0] == "cd":
        targets = [w.rstrip(")") for w in words[1:] if not w.startswith("-")]
        here = resolve(targets[0] if targets else "~", here)
        continue
    if not words or words[0] != "git":
        continue
    args, directory, i = words[1:], here, 0
    while i < len(args) and args[i].startswith("-"):  # git global options
        if args[i] in ("-C", "-c", "--git-dir", "--work-tree") and i + 1 < len(args):
            if args[i] == "-C":
                directory = resolve(args[i + 1], directory)
            i += 2
        else:
            i += 1
    if i >= len(args):
        continue
    sub, rest = args[i], args[i + 1:]

    if sub in ("checkout", "switch"):
        creating = ("-b", "-B") if sub == "checkout" else ("-c", "-C", "--create", "--force-create")
        names = [a for a in rest if not a.startswith("-")]
        if "--" in rest:
            pass  # `git checkout <tree> -- <paths>` restores files, it does not switch
        elif any(a in creating for a in rest):
            idx = next(k for k, a in enumerate(rest) if a in creating)
            if idx + 1 < len(rest):
                switched[directory] = rest[idx + 1]
        elif names:
            switched[directory] = names[0]
        continue

    if sub == "commit":
        branch = branch_in(directory)
        if branch in PROTECTED:
            block("git commit on " + branch)
        continue

    if sub != "push":
        continue
    if any(a in ("--all", "--mirror") for a in rest):
        block("git push --all/--mirror would update protected branches")
    takes_value = {"-o", "--push-option", "--repo", "--receive-pack", "--exec"}
    positional, skip = [], False
    for a in rest:
        if skip:
            skip = False
        elif a in takes_value:
            skip = True
        elif not a.startswith("-"):
            positional.append(a)
    refspecs = positional[1:]  # first positional is the remote
    for ref in refspecs:
        if branch_of(ref) in PROTECTED:
            block("git push targets " + branch_of(ref))
    if not refspecs:
        branch = branch_in(directory)
        if branch in PROTECTED:
            block("git push from " + branch + " would push " + branch)
sys.exit(0)
'
