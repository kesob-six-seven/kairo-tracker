#!/usr/bin/env python3
from pathlib import Path

p = Path("android/app/src/main/res/values/styles.xml")
if p.exists():
    s = p.read_text(encoding="utf-8")
    if "windowBackground" not in s:
        items = (
            '        <item name="android:windowBackground">#08080A</item>\n'
            '        <item name="android:statusBarColor">#08080A</item>\n'
            '        <item name="android:navigationBarColor">#08080A</item>\n'
            '    </style>'
        )
        s = s.replace("</style>", items, 1)
        p.write_text(s, encoding="utf-8")
