"""Manual, disposable emulator only. Never run on a personal device: sets debug APK preferences."""
import json
import pathlib
import re
import shlex
import subprocess
import sys
import time

out = pathlib.Path(sys.argv[1])
pkg = "com.felipeserver.nous_readitlater"
activity = pkg + "/.MainActivity"

def adb(*args, timeout=60, binary=False):
    return subprocess.check_output(["adb", *args], timeout=timeout, text=not binary)

def shell(*args, timeout=60):
    return adb("shell", shlex.join(args), timeout=timeout)

def prefs(name, body):
    xml = '<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map>' + body + '</map>'
    subprocess.run(["adb", "shell", "run-as", pkg, "mkdir", "-p", "shared_prefs"], check=True)
    subprocess.run(["adb", "shell", "run-as", pkg, "tee", "shared_prefs/" + name + ".xml"],
                   input=xml.encode(), stdout=subprocess.DEVNULL, check=True)

def screenshot(name):
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True))

def parse_gfx(text):
    result = {}
    for label, key in [("Total frames rendered", "frames"), ("Janky frames", "janky"),
                       ("50th percentile", "p50_ms"), ("90th percentile", "p90_ms"),
                       ("95th percentile", "p95_ms"), ("99th percentile", "p99_ms"),
                       ("Number Missed Vsync", "missed_vsync"), ("Number Slow UI thread", "slow_ui"),
                       ("Number Slow bitmap uploads", "slow_uploads"), ("Number Slow issue draw commands", "slow_draw"),
                       ("Number Frame deadline missed", "deadline_missed")]:
        m = re.search(r"^" + re.escape(label) + r":\s*(\d+)", text, re.M)
        if m:
            result[key] = int(m[1])
    return result

def main():
    # Refuse any physical device.
    assert shell("getprop", "ro.kernel.qemu").strip() == "1", "Emulator only"
    apk, = out.glob("*.apk")
    adb("install", "-r", str(apk), timeout=180)
    shell("am", "force-stop", pkg)
    prefs("first_launch_onboarding", '<boolean name="complete" value="true"/>')
    shell("svc", "wifi", "disable")
    shell("svc", "data", "disable")
    shell("wm", "size", "1080x2400")
    shell("wm", "density", "440")
    (out / "device.txt").write_text(shell("getprop") + "\n" + shell("dumpsys", "display") + "\n" + shell("dumpsys", "SurfaceFlinger"))
    article = "Folio benchmark fixture\n\n" + "\n\n".join(
        f"Section {i}. The reader renders an editorial paragraph with repeated words, text layout and a moving background. "
        "A consistent article lets us compare graphics performance across rendering profiles. " * 3 for i in range(1, 65))
    results = []
    for mode in ("full", "opaque", "no_motion", "opaque_no_motion", "full"):
        profile = "Quality"
        index = len(results) + 1
        name = f"{index}-{mode}"
        shell("am", "force-stop", pkg)
        opaque = str(mode.startswith("opaque")).lower()
        prefs("nous_preferences", f'<string name="theme">dark</string><string name="glass_performance">{profile}</string><boolean name="glass_reduce_transparency" value="{opaque}"/>')
        for setting in ("animator_duration_scale", "transition_animation_scale", "window_animation_scale"):
            shell("settings", "put", "global", setting, "0" if "no_motion" in mode else "1")
        shell("am", "start", "-W", "-n", activity, "-a", "android.intent.action.SEND", "-t", "text/plain", "--es", "android.intent.extra.TEXT", article, timeout=120)
        time.sleep(12)
        screenshot(name + "-before")
        shell("uiautomator", "dump", "/sdcard/folio-bench.xml")
        ui = shell("cat", "/sdcard/folio-bench.xml")
        (out / (name + "-ui.txt")).write_text(ui)
        assert "Folio benchmark fixture" in ui or "Section 1." in ui, "Reader fixture was not visible"
        config = """buffers { size_kb: 32768 fill_policy: RING_BUFFER }
data_sources { config { name: "linux.ftrace" ftrace_config {
  ftrace_events: "sched/sched_switch"
  ftrace_events: "sched/sched_wakeup"
  atrace_categories: "gfx"
  atrace_categories: "view"
  atrace_categories: "input"
  atrace_apps: "com.felipeserver.nous_readitlater"
} } }
data_sources { config { name: "android.surfaceflinger.frametimeline" } }
duration_ms: 18000
"""
        remote = "/data/misc/perfetto-traces/folio-" + name
        proc = subprocess.Popen(["adb", "shell", "perfetto", "--txt", "-c", "-", "-o", remote], stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
        proc.stdin.write(config.encode())
        proc.stdin.close()
        time.sleep(1)
        shell("dumpsys", "gfxinfo", pkg, "reset")
        # Repeat identical gestures; capture all counters over the entire window.
        for i in range(12):
            y1, y2 = (1800, 550) if i % 4 < 2 else (550, 1800)
            shell("input", "swipe", "520", str(y1), "520", str(y2), "350")
            time.sleep(.2)
        gfx = shell("dumpsys", "gfxinfo", pkg, "framestats")
        (out / (name + "-gfx.txt")).write_text(gfx)
        (out / (name + "-memory.txt")).write_text(shell("dumpsys", "meminfo", pkg))
        screenshot(name + "-after")
        metrics = parse_gfx(gfx)
        assert metrics.get("frames", 0) >= 20, "Not enough frames"
        proc.wait(timeout=35)
        if proc.returncode == 0:
            adb("pull", remote, str(out / (name + ".perfetto-trace")))
        else:
            (out / (name + "-trace-error.txt")).write_bytes(proc.stderr.read())
        results.append(dict(profile=profile, mode=mode, trace_ok=proc.returncode == 0, **metrics))
        (out / "results.json").write_text(json.dumps(results, indent=2))
    print(json.dumps(results, indent=2))

if __name__ == "__main__":
    main()
