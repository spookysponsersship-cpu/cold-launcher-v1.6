#!/usr/bin/env python3
"""Patch the original CS Launcher Plus APK with a small in-game performance monitor."""
from pathlib import Path
import re
import sys

root = Path(sys.argv[1] if len(sys.argv) > 1 else "decoded")
arrays = root / "res/values/arrays.xml"
if not arrays.exists():
    raise SystemExit("Missing decoded/res/values/arrays.xml")

xml = arrays.read_text(encoding="utf-8")
pattern = r'(<string-array name="menu_ingame">)(.*?)(</string-array>)'
m = re.search(pattern, xml, re.S)
if not m:
    raise SystemExit("menu_ingame array not found")
body = m.group(2)
if "Performance Monitor" not in body:
    body = body.rstrip() + "\n        <item>Performance Monitor</item>\n    "
    xml = xml[:m.start(2)] + body + xml[m.end(2):]
    arrays.write_text(xml, encoding="utf-8")

# Add the eighth icon slot. 0x7f080274 is the adapter's own fallback icon,
# so this does not introduce a new resource ID or alter the existing seven.
adapter = next(root.glob("smali*/com/craftstudio/cslauncher/game/GameMenuAdapter.smali"), None)
if adapter is None:
    raise SystemExit("GameMenuAdapter.smali not found")
s = adapter.read_text(encoding="utf-8")
if "0x7f080274\n    .end array-data" not in s:
    old = """.method static constructor <clinit>()V
    .locals 1

    const/4 v0, 0x7"""
    new = """.method static constructor <clinit>()V
    .locals 1

    const/16 v0, 0x8"""
    if old not in s:
        raise SystemExit("Could not locate INGAME_ICONS array initializer")
    s = s.replace(old, new, 1)
    anchor = """        0x7f08027c
    .end array-data"""
    if anchor not in s:
        raise SystemExit("Could not locate final existing in-game icon")
    s = s.replace(anchor, """        0x7f08027c
        0x7f080274
    .end array-data""", 1)
    adapter.write_text(s, encoding="utf-8")

game = next(root.glob("smali*/com/craftstudio/cslauncher/game/GameActivity.smali"), None)
if game is None:
    raise SystemExit("GameActivity.smali not found")
s = game.read_text(encoding="utf-8")
method = ".method synthetic lambda$initLayout$8$com-craftstudio-cslauncher-game-GameActivity(Landroid/widget/AdapterView;Landroid/view/View;IJ)V"
start = s.find(method)
if start < 0:
    raise SystemExit("In-game menu click handler not found")
end = s.find(".end method", start)
chunk = s[start:end]
if "PerformanceDashboard;->show" not in chunk:
    chunk = chunk.replace("    .locals 0", "    .locals 1", 1)
    needle = "    invoke-static {p2}, Lcom/craftstudio/cslauncher/game/GameMenuMotion;->tap(Landroid/view/View;)V\n"
    if needle not in chunk:
        raise SystemExit("Menu click hook not found")
    hook = needle + """
    # New eighth menu item: open the lightweight monitor.
    const/4 v0, 0x7
    if-ne p3, v0, :cl_keep_existing_menu
    invoke-static {p0}, Lcom/craftstudio/cslauncher/game/PerformanceDashboard;->show(Landroid/app/Activity;)V
    goto :goto_0
    :cl_keep_existing_menu
"""
    chunk = chunk.replace(needle, hook, 1)
    s = s[:start] + chunk + s[end:]
    game.write_text(s, encoding="utf-8")

# A self-contained dialog avoids new Android resources and leaves all original
# menu actions intact. It reports display refresh rate, not game FPS.
smali_dir = root / "smali_classes2/com/craftstudio/cslauncher/game"
smali_dir.mkdir(parents=True, exist_ok=True)
dashboard = smali_dir / "PerformanceDashboard.smali"
dashboard.write_text(""".class public final Lcom/craftstudio/cslauncher/game/PerformanceDashboard;
.super Ljava/lang/Object;
.source "PerformanceDashboard.java"

.method public static show(Landroid/app/Activity;)V
    .locals 5

    new-instance v0, Landroid/app/AlertDialog$Builder;
    invoke-direct {v0, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    const-string v1, "COLD LAUNCHER PERFORMANCE"
    invoke-virtual {v0, v1}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;
    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;
    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    const-string v2, "Display refresh rate: "
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    move-result-object v1

    invoke-virtual {p0}, Landroid/app/Activity;->getWindowManager()Landroid/view/WindowManager;
    move-result-object v2
    invoke-interface {v2}, Landroid/view/WindowManager;->getDefaultDisplay()Landroid/view/Display;
    move-result-object v2
    invoke-virtual {v2}, Landroid/view/Display;->getRefreshRate()F
    move-result v3
    invoke-static {v3}, Ljava/lang/Float;->toString(F)Ljava/lang/String;
    move-result-object v3
    invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    move-result-object v1

    const-string v2, " Hz\\n\\nGame FPS: Not yet connected to the renderer.\\nFrame-time: Not yet available.\\n"
    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
    move-result-object v1
    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;
    move-result-object v0

    const-string v1, "CLOSE"
    const/4 v2, 0x0
    invoke-virtual {v0, v1, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;
    move-result-object v0
    invoke-virtual {v0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;
    move-result-object v0
    return-void
.end method
""", encoding="utf-8")


# Add Performance at the far-right end of the existing bottom navigation dock.
# Clone the final native nav item so its sizing, spacing and selector match exactly.
import xml.etree.ElementTree as ET
ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
ET.register_namespace("app", "http://schemas.android.com/apk/res-auto")

nav_layouts = sorted((root / "res").glob("layout*/activity_cs_ui.xml"))
if not nav_layouts:
    raise SystemExit("Bottom navigation layout variants not found")
for nav_path in nav_layouts:
    tree = ET.parse(nav_path)
    nav_root = tree.getroot()
    items = next((n for n in nav_root.iter()
                  if n.get(ANDROID + "id") in ("@id/top_nav_items", "@+id/top_nav_items")), None)
    if items is None:
        raise SystemExit("top_nav_items missing in " + str(nav_path))
    existing = next((n for n in items.iter()
                     if n.get(ANDROID + "id") in ("@id/nav_performance", "@+id/nav_performance")), None)
    if existing is None:
        last = next((n for n in items
                     if n.get(ANDROID + "id") in ("@id/nav_logs", "@+id/nav_logs")), None)
        if last is None:
            raise SystemExit("nav_logs anchor missing in " + str(nav_path))
        button = ET.fromstring(ET.tostring(last, encoding="unicode"))
        button.set(ANDROID + "id", "@+id/nav_performance")
        button.set(ANDROID + "src", "@drawable/cl_nav_performance")
        button.set(ANDROID + "contentDescription", "Performance")
        button.set(ANDROID + "onClick", "openPerformanceDashboard")
        button.set(ANDROID + "clickable", "true")
        button.set(ANDROID + "focusable", "false")
        button.set(ANDROID + "focusableInTouchMode", "false")
        items.append(button)
    tree.write(nav_path, encoding="utf-8", xml_declaration=True)
    print("Added dock Performance icon:", nav_path)

# Minimal matching vector icon (sliders/tuning).
drawable = root / "res/drawable/cl_nav_performance.xml"
drawable.parent.mkdir(parents=True, exist_ok=True)
drawable.write_text("""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FFFFFFFF"
        android:pathData="M4,7h6v2H4zM14,7h6v2h-6zM10,5h4v6h-4zM4,15h2v2H4zM10,15h10v2H10zM6,13h4v6H6z" />
</vector>
""", encoding="utf-8")

launcher = next(root.glob("smali*/com/craftstudio/cslauncher/LauncherActivity.smali"), None)
if launcher is None:
    raise SystemExit("LauncherActivity.smali not found for dock callback")
ls = launcher.read_text(encoding="utf-8")
callback = ".method public openPerformanceDashboard(Landroid/view/View;)V"
if callback not in ls:
    ls += """
.method public openPerformanceDashboard(Landroid/view/View;)V
    .locals 0
    invoke-static {p0}, Lcom/craftstudio/cslauncher/game/PerformanceDashboard;->show(Landroid/app/Activity;)V
    return-void
.end method
"""
    launcher.write_text(ls, encoding="utf-8")
    print("Added bottom-dock Performance click callback to LauncherActivity.")

print("Performance Monitor is placed in the bottom navigation dock, not the Home action row.")
print("The Selected Profile, Edit and Play controls remain in their original Home positions.")
