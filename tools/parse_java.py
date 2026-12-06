"""tree-sitter syntax gate: parses every Java file and reports ERROR nodes."""
import glob, sys
from tree_sitter import Language, Parser
import tree_sitter_java

LANG = Language(tree_sitter_java.language())
parser = Parser(LANG)

bad = 0
for path in sorted(glob.glob('src/main/java/**/*.java', recursive=True)):
    src = open(path, 'rb').read()
    tree = parser.parse(src)
    stack = [tree.root_node]
    errs = []
    while stack:
        n = stack.pop()
        if n.type == 'ERROR' or n.is_missing:
            errs.append((n.start_point, n.end_point, n.type))
        stack.extend(n.children)
    if errs:
        bad += 1
        print(path)
        for e in errs[:6]:
            print('   ', e)
print('files with parse errors:', bad)
sys.exit(1 if bad else 0)
