#!/usr/bin/env python3
from pathlib import Path
import re
import xml.etree.ElementTree as ET
import sys

root = Path(sys.argv[1] if len(sys.argv) > 1 else "decoded")
arrays = root / "res/values/arrays.xml"
xml = arrays.read_text(encoding="utf-8")
pat = r'(<string-array name="menu_ingame">)(.*?)(</string-array>)'
m = re.search(pat, xml, re.S)
if not m: raise SystemExit("menu_ingame array not found")
body = m.group(2)
if "Screen Recorder" not in body:
    body = body.rstrip() + "\n        <item>Screen Recorder</item>\n    "
    xml = xml[:m.start(2)] + body + xml[m.end(2):]
    arrays.write_text(xml, encoding="utf-8")

# The Performance patch reserves indices 0..7. Recorder is the ninth item (index 8).
adapter = next(root.glob("smali*/com/craftstudio/cslauncher/game/GameMenuAdapter.smali"), None)
if adapter is None: raise SystemExit("GameMenuAdapter.smali not found")
s = adapter.read_text(encoding="utf-8")
if s.count("0x7f080274") < 2:
    anchor = "        0x7f080274\n    .end array-data"
    if anchor not in s: raise SystemExit("Performance fallback icon slot not found")
    s = s.replace(anchor, "        0x7f080274\n        0x7f080274\n    .end array-data", 1)
    adapter.write_text(s, encoding="utf-8")

game = next(root.glob("smali*/com/craftstudio/cslauncher/game/GameActivity.smali"), None)
if game is None: raise SystemExit("GameActivity.smali not found")
s = game.read_text(encoding="utf-8")
method = ".method synthetic lambda$initLayout$8$com-craftstudio-cslauncher-game-GameActivity(Landroid/widget/AdapterView;Landroid/view/View;IJ)V"
start = s.find(method)
if start < 0: raise SystemExit("In-game menu click handler not found")
end = s.find(".end method", start)
chunk = s[start:end]
if "RecorderMenuEntry;->launch" not in chunk:
    needle = "    invoke-static {p2}, Lcom/craftstudio/cslauncher/game/GameMenuMotion;->tap(Landroid/view/View;)V\n"
    if needle not in chunk: raise SystemExit("Menu click animation hook not found")
    hook = needle + """
    const/16 v0, 0x8
    if-ne p3, v0, :cl_recorder_keep
    invoke-static {p0}, Lcom/craftstudio/cslauncher/game/RecorderMenuEntry;->launch(Landroid/app/Activity;)V
    goto :goto_0
    :cl_recorder_keep
"""
    chunk = chunk.replace(needle, hook, 1)
    s = s[:start] + chunk + s[end:]
    game.write_text(s, encoding="utf-8")

# Add recorder permission/service/consent activity to the decoded original manifest.
manifest = root / "AndroidManifest.xml"
tree = ET.parse(manifest)
mr = tree.getroot()
android = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
ET.register_namespace("tools", "http://schemas.android.com/tools")
for perm in ("android.permission.FOREGROUND_SERVICE", "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION"):
    if not any(e.tag == "uses-permission" and e.get(android+"name") == perm for e in mr):
        ET.SubElement(mr, "uses-permission", {android+"name":perm})
app = mr.find("application")
if app is None: raise SystemExit("Manifest application missing")
def ensure(tag, name, attrs):
    for e in app.findall(tag):
        if e.get(android+"name") == name: return
    ET.SubElement(app, tag, {android+"name":name, **{android+k:v for k,v in attrs.items()}})
ensure("activity", "net.kdt.pojavlaunch.services.RecorderConsentActivity", {
    "exported":"false", "process":":game", "theme":"@android:style/Theme.Translucent.NoTitleBar",
    "screenOrientation":"sensorLandscape"
})
ensure("service", "net.kdt.pojavlaunch.services.ScreenRecorderService", {
    "exported":"false", "process":":game", "foregroundServiceType":"mediaProjection"
})
tree.write(manifest, encoding="utf-8", xml_declaration=True)
print("Screen Recorder menu entry, consent activity and recording service manifest added.")
