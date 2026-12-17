#!/usr/bin/env python3
import json
import re
import shutil
from pathlib import Path

# 1. Apply dark OLED window & system bar theme
styles_path = Path("android/app/src/main/res/values/styles.xml")
if styles_path.exists():
    s = styles_path.read_text(encoding="utf-8")
    if "windowBackground" not in s:
        items = (
            '        <item name="android:windowBackground">#08080A</item>\n'
            '        <item name="android:statusBarColor">#08080A</item>\n'
            '        <item name="android:navigationBarColor">#08080A</item>\n'
            '    </style>'
        )
        s = s.replace("</style>", items, 1)
        styles_path.write_text(s, encoding="utf-8")

# 2. Sync Android versionName & versionCode from package.json
pkg_path = Path("package.json")
gradle_path = Path("android/app/build.gradle")
if pkg_path.exists() and gradle_path.exists():
    raw_ver = json.loads(pkg_path.read_text(encoding="utf-8")).get("version", "1.5.0")
    parts = [int(x) for x in raw_ver.split(".") if x.isdigit()]
    major = parts[0] if len(parts) > 0 else 1
    minor = parts[1] if len(parts) > 1 else 5
    patch = parts[2] if len(parts) > 2 else 0
    version_name = f"{major}.{minor}" if patch == 0 else f"{major}.{minor}.{patch}"
    version_code = major * 10 + minor if patch == 0 else major * 100 + minor * 10 + patch

    g = gradle_path.read_text(encoding="utf-8")
    g = re.sub(r'versionCode\s+\d+', f'versionCode {version_code}', g, count=1)
    g = re.sub(r'versionName\s+"[^"]*"', f'versionName "{version_name}"', g, count=1)
    gradle_path.write_text(g, encoding="utf-8")
    print(f"Set Android versionName={version_name}, versionCode={version_code}")

# 3. Install native FocusTimerService & FocusNotificationPlugin for lock-screen + normal notifications
java_dir = Path("android/app/src/main/java/com/kairo/studytracker")
native_dir = Path("android-native")
if java_dir.exists() and native_dir.exists():
    for java_file in native_dir.glob("*.java"):
        shutil.copy2(java_file, java_dir / java_file.name)

    main_act = java_dir / "MainActivity.java"
    main_act.write_text(
        "package com.kairo.studytracker;\n\n"
        "import android.os.Bundle;\n"
        "import com.getcapacitor.BridgeActivity;\n\n"
        "public class MainActivity extends BridgeActivity {\n"
        "    @Override\n"
        "    public void onCreate(Bundle savedInstanceState) {\n"
        "        registerPlugin(FocusNotificationPlugin.class);\n"
        "        super.onCreate(savedInstanceState);\n"
        "    }\n"
        "}\n",
        encoding="utf-8",
    )

# 4. Declare Foreground Service & Notification permissions in AndroidManifest.xml
manifest_path = Path("android/app/src/main/AndroidManifest.xml")
if manifest_path.exists():
    m = manifest_path.read_text(encoding="utf-8")
    perms = [
        '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
        '<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />',
        '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />',
        '<uses-permission android:name="android.permission.WAKE_LOCK" />',
    ]
    for perm in perms:
        if perm not in m:
            m = m.replace("<application", f"    {perm}\n\n    <application", 1)

    if "FocusTimerService" not in m:
        service_xml = (
            '        <service\n'
            '            android:name=".FocusTimerService"\n'
            '            android:exported="false"\n'
            '            android:foregroundServiceType="specialUse">\n'
            '            <property\n'
            '                android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"\n'
            '                android:value="Active study focus timer live notification" />\n'
            '        </service>\n'
            '    </application>'
        )
        m = m.replace("</application>", service_xml, 1)
    manifest_path.write_text(m, encoding="utf-8")
    print("Configured AndroidManifest.xml with FocusTimerService & notification permissions")
