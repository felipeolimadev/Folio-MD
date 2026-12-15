#!/usr/bin/env python3
"""Verify the exact immutable publication promoted to official main; no local fallback."""
import argparse, base64, json, time, urllib.request, urllib.error
from pathlib import Path
from sync_design_system import credentials
root = Path(__file__).resolve().parents[1]
pin = json.loads((root / "gradle/nous-design-system.lock.json").read_text())
p = argparse.ArgumentParser()
p.add_argument("--verify-pinned", action="store_true", required=True)
p.add_argument("--wait-seconds", type=int, default=0)
args = p.parse_args()
user, token = credentials()
basic = base64.b64encode((user+":"+token).encode()).decode()
repo = "felipeolimadev/Design-System-NOUS"
def read(url, auth):
    req = urllib.request.Request(url, headers={"Authorization":auth,"User-Agent":"folio-artefact-pin"})
    with urllib.request.urlopen(req,timeout=30) as r: return r.read()
deadline = time.monotonic()+args.wait_seconds
while True:
    try:
        run = json.loads(read("https://api.github.com/repos/"+repo+"/actions/runs/"+str(pin["publication_run_id"]), "Bearer "+token))
        assert run["head_sha"] == pin["publication_sha"] and run["head_branch"] == pin["publication_branch"], "Publication provenance mismatch"
        if run["status"] != "completed":
            if time.monotonic() >= deadline: raise RuntimeError("NOUS publication pending")
            time.sleep(15); continue
        assert run["conclusion"] == "success", "NOUS publication failed"
        assert pin["branch"] == "main", "Official source must be main"
        api = "https://api.github.com/repos/" + repo
        def api_json(path):
            return json.loads(read(api + path, "Bearer " + token))
        ancestry = api_json("/compare/" + pin["source_sha"] + "...main")
        assert ancestry["status"] in ("identical", "ahead"), "Pinned source is not on official main"
        def root_entries(sha):
            commit = api_json("/git/commits/" + sha)
            return {e["path"]: e["sha"] for e in api_json("/git/trees/" + commit["tree"]["sha"])["tree"]}
        source = root_entries(pin["source_sha"])
        published = root_entries(pin["publication_sha"])
        for path in ("designsystem", "backdrop", "build.gradle.kts", "settings.gradle.kts", "gradle.properties", "gradle"):
            assert source.get(path) is not None and source[path] == published.get(path), "Promoted library differs from immutable publication: " + path
        for artifact in ("designsystem","backdrop"):
            v=pin["version"]
            path=f"https://maven.pkg.github.com/{repo}/com/nous/{artifact}/{v}/{artifact}-{v}.pom"
            pom=read(path,"Basic "+basic)
            assert v.encode() in pom, "Maven POM version mismatch"
        print("Verified official main Maven version "+pin["version"]+" at "+pin["source_sha"])
        break
    except urllib.error.HTTPError as exc:
        if time.monotonic() >= deadline: raise SystemExit(f"NOUS package verification HTTP {exc.code}")
        time.sleep(15)
