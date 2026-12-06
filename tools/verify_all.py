"""One-shot project gate: JSON validity, texture refs, java syntax, static call arity.

Run: python3 tools/verify_all.py
"""
import glob, json, os, re, subprocess, sys

problems = []

# ---- 1) JSON validity
for p in glob.glob('src/main/resources/**/*.json', recursive=True):
    try:
        json.load(open(p))
    except Exception as e:
        problems.append(f'JSON {p}: {e}')

# ---- 2) texture references
tex = set()
root = 'src/main/resources/assets/snowyrails/textures'
for dirpath, _, files in os.walk(root):
    for f in files:
        rel = os.path.relpath(os.path.join(dirpath, f), root).replace('\\', '/')
        tex.add(rel.rsplit('.', 1)[0])
for p in glob.glob('src/main/resources/assets/**/models/**/*.json', recursive=True) + \
         glob.glob('src/main/resources/assets/**/blockstates/*.json', recursive=True):
    d = json.load(open(p))

    def walk(o):
        if isinstance(o, dict):
            for k, v in o.items():
                if k in ('texture', 'textures') and isinstance(v, str):
                    if not v.startswith('#') and ':' not in v and v not in tex:
                        problems.append(f'TEXTURE {p}: {v}')
                walk(v)
        elif isinstance(o, list):
            for v in o:
                walk(v)
    walk(d)

# ---- 3) lang keys used from java exist
lang = json.load(open('src/main/resources/assets/snowyrails/lang/en_us.json'))
used = set()
for p in glob.glob('src/main/java/**/*.java', recursive=True):
    s = open(p).read()
    used.update(re.findall(r'Component\.translatable\("([\w.]+)"', s))
    used.update(re.findall(r'"(snowyrails\.[\w.]+)"', s))
for k in sorted(used):
    if k.startswith('snowyrails.') and k not in lang:
        problems.append(f'LANG en_us missing: {k}')
ru = json.load(open('src/main/resources/assets/snowyrails/lang/ru_ru.json'))
for k in sorted(used):
    if k.startswith('snowyrails.') and k not in ru:
        problems.append(f'LANG ru_ru missing: {k}')

# ---- 4) java gate scripts
for script in ('tools/parse_java.py', 'tools/check_static_calls.py'):
    r = subprocess.run([sys.executable, script], capture_output=True, text=True)
    for line in (r.stdout or '').splitlines():
        if 'suspicious static calls' in line or 'parse errors' in line:
            print(f'[{script}] {line}')
    if r.returncode != 0:
        problems.append(f'{script} failed')

print()
if problems:
    for p in problems:
        print(p)
print(f'problems: {len(problems)}')
sys.exit(1 if problems else 0)
