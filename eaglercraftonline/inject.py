#!/usr/bin/env python3
"""Adds the Eaglercraft Online page scripts to a built 1.8.8 HTML: eaglercraft-online-net.js (Realms, regions,
accounts) and wispcraft.js (java:// servers through Wisp: Realms joins, Java servers)."""
import os, re, sys

here = os.path.dirname(os.path.abspath(__file__))
html_path = sys.argv[1]
names = ["eaglercraft-online-net.js", "wispcraft.js"]
html = open(html_path, encoding="utf-8").read()
if "__eaglercraftOnlineNet" in html:
    sys.exit(0)
tags = ""
for n in names:
    js = open(os.path.join(here, n), encoding="utf-8").read()
    js = re.sub(r"</(script)", r"<\\/\1", js, flags=re.I)
    tags += '<script type="text/javascript">\n' + js + "\n</script>\n"
i = html.find("<script")
if i < 0:
    sys.exit("no <script> in " + html_path)
html = html[:i] + tags + html[i:]
open(html_path, "w", encoding="utf-8").write(html)
print("injected", names, "into", html_path)
