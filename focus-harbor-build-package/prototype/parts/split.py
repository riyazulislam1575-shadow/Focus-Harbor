#!/usr/bin/env python3
# Split index.html into editable parts (parts/) — inverse of assemble.py. Run from anywhere.
import os, re
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SRC = os.path.join(ROOT, 'index.html')
s = open(SRC, encoding='utf-8').read()

# style
i = s.index('<style>') + len('<style>'); j = s.index('</style>', i)
style = s[i:j]
# script
a = s.index('<script>') + len('<script>'); b = s.index('</script>', a)
js = s[a:b]
shell = s[:i] + '/*__CSS__*/' + s[j:a] + '/*__JS__*/' + s[b:]

marks = ['/* =================== Focus Harbor — working prototype',
         '/* =================== Views: shared helpers',
         '/* =================== SETTINGS (§16)',
         '/* =================== PAUSE & EMERGENCY ALLOWANCE (§8',
         '/* =================== SIMULATED ANDROID DEVICE',
         '/* =================== WAVE AUDIO ENGINE',
         '/* =================== ACTIONS:']
pos = [js.index(m) for m in marks]
assert pos == sorted(pos), pos
names = ['icons.js', 'core.js', 'views1.js', 'views2.js', 'views3.js', 'device.js', 'audio.js', 'actions.js']
chunks = [js[:pos[0]]] + [js[pos[k]:pos[k + 1]] for k in range(len(pos) - 1)] + [js[pos[-1]:]]
assert len(chunks) == len(names), (len(chunks), len(names))
os.makedirs(os.path.join(HERE), exist_ok=True)
open(os.path.join(HERE, 'app.css'), 'w', encoding='utf-8').write(style)
open(os.path.join(HERE, 'shell.html'), 'w', encoding='utf-8').write(shell)
for n, c in zip(names, chunks):
    open(os.path.join(HERE, n), 'w', encoding='utf-8').write(c)
    print(f'{n:12s} {len(c):7d} chars, starts: {c.lstrip()[:60]!r}')

# round-trip check
out = (shell.replace('/*__CSS__*/', style)
            .replace('/*__JS__*/', ''.join(chunks)))
print('round-trip identical:', out == s)
