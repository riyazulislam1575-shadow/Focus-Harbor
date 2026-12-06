#!/usr/bin/env python3
# Assemble ../index.html from the parts in this folder.  Usage: python3 parts/assemble.py
import os
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
rd = lambda f: open(os.path.join(HERE, f), encoding='utf-8').read()
VER = open(os.path.join(HERE, 'VERSION'), encoding='utf-8').read().strip()  # D-088 (2026-12-04): the in-app version badge (<title> + sidebar) follows this number = the index-vNN.html backup of the build — bump parts/VERSION together with every new backup
shell = rd('shell.html').replace('__VER__', VER)  # the two __VER__ placeholders in shell.html take the number
html = (shell
        .replace('/*__CSS__*/', rd('app.css'))
        .replace('/*__JS__*/', ''.join(rd(f) for f in ['icons.js', 'core.js', 'views1.js', 'views2.js', 'views3.js', 'device.js', 'audio.js', 'actions.js'])))
open(os.path.join(ROOT, 'index.html'), 'w', encoding='utf-8').write(html)
print('assembled', len(html), 'chars →', os.path.join(ROOT, 'index.html'))
