import re, sys, os, json, glob

errors=[]
def add(p,msg): errors.append(f"{p}: {msg}")

# index packages
pkg={}
for p in glob.glob('src/main/java/**/*.java', recursive=True):
    src=open(p).read()
    m=re.search(r'^package ([\w.]+);', src, re.M)
    pkg[p]=m.group(1) if m else ''

def qname_for(path):
    base=os.path.basename(path)[:-5]
    return pkg[path]+'.'+base

byname={}
for p in pkg:
    byname.setdefault(os.path.basename(p)[:-5], []).append(p)

# collect static references used anywhere
all_src={p:open(p).read() for p in pkg}
global_refs={}
for p,s in all_src.items():
    for m in re.finditer(r'\b([A-Z][A-Za-z0-9_]*)\b', s):
        pass

for path, src in all_src.items():
    # imports of our own classes
    for m in re.finditer(r'^import (com\.snowyrails[\w.]*)\.(\w+);', src, re.M):
        cls=m.group(2)
        if cls not in byname:
            add(path, f"imports missing class {cls}")

# unresolved capitalised identifiers: check class exists in our source or is imported from minecraft/forge/java
std=set()
for path, src in all_src.items():
    pass

for path, src in all_src.items():
    imports=set(re.findall(r'^import (?:static )?([\w.]+);', src, re.M))
    imported_simple={i.split('.')[-1] for i in imports}
    body=re.sub(r'^(import|package).*$', '', src, flags=re.M)
    body=re.sub(r'//.*|/\*.*?\*/', '', body, flags=re.S)
    body=re.sub(r'"(?:[^"\\]|\\.)*"', '""', body)
    for m in re.finditer(r'(?<![\w."])([A-Z][A-Za-z0-9_]*)\b', body):
        name=m.group(1)
        if name in imported_simple: continue
        if name in byname: continue
        if name in pkg[path].split('.')[-1]: continue
        if name.isupper() or re.fullmatch(r'[A-Z][a-z]+[A-Z0-9][A-Za-z0-9]*|[A-Z][A-Z0-9]+', name):
            add(path, f"maybe unresolved type/constant: {name}")

for e in errors:
    print(e)
print("TOTAL", len(errors))
