"""Checks every `OurClass.method(args)` static call against the declared methods."""
import glob, re, sys
from collections import defaultdict

def split_args(a):
    depth = 0
    out, cur = [], ''
    for ch in a:
        if ch in '<(':
            depth += 1
        elif ch in '>)':
            depth -= 1
        if ch == ',' and depth == 0:
            out.append(cur); cur = ''
        else:
            cur += ch
    if cur.strip():
        out.append(cur)
    return out

decls = defaultdict(set)   # class -> {name/arity}
files = sorted(glob.glob('src/main/java/**/*.java', recursive=True))
text = {p: open(p).read() for p in files}

cls_of = {}
for p in files:
    s = text[p]
    m = re.search(r'(?:class|interface|enum|record)\s+(\w+)', s)
    if m:
        cls_of[p] = m.group(1)

for p in files:
    s = text[p]
    cls = cls_of.get(p)
    if not cls:
        continue
    for m in re.finditer(r'\b(?:public|protected|private)\s+(?:static\s+)?(?:final\s+)?[\w<>\[\],.?\s]+?\b(\w+)\s*\(([^)]*)\)\s*(?:throws [\w.,\s]+)?\{', s):
        name, args = m.group(1), m.group(2).strip()
        n = 0 if not args else len([a for a in split_args(args)])
        decls[cls].add((name, n))
        decls[cls].add((name, -1))

problems = []
for p in files:
    s = text[p]
    s_nc = re.sub(r'//[^\n]*', '', s)
    s_nc = re.sub(r'"(?:[^"\\]|\\.)*"', '""', s_nc)
    for m in re.finditer(r'\b([A-Z]\w*)\.(\w+)\(', s_nc):
        cname, meth = m.group(1), m.group(2)
        if cname not in decls:
            continue
        if meth == 'class' or meth == 'this' or meth == 'super':
            continue
        # find arity by simple paren matching
        i = s_nc.index('(', m.end() - 1)
        depth, j = 0, i
        while j < len(s_nc):
            if s_nc[j] == '(':
                depth += 1
            elif s_nc[j] == ')':
                depth -= 1
                if depth == 0:
                    break
            j += 1
        args = s_nc[i + 1:j].strip()
        n = 0 if not args else len(split_args(args))
        if (meth, -1) in decls[cname]:
            continue
        if (meth, n) in decls[cname]:
            continue
        lines = s_nc[:m.start()].count('\n') + 1
        problems.append(f'{p}:{lines}  {cname}.{meth}/{n}')

for pr in problems:
    print(pr)
print('suspicious static calls:', len(problems))
