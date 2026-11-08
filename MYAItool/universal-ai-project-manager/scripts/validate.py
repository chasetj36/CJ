from pathlib import Path
import re
root = Path(__file__).resolve().parents[1]
required = ['SKILL.md', 'README.md', 'VALIDATION.md']
required += ['references/core/' + n + '.md' for n in ['operating-contract','state-model','reporting','decisions']]
required += ['references/workflows/' + n + '.md' for n in ['intake-plan','execute-status','change-recovery','handoff-close']]
required += ['references/adapters/' + n + '.md' for n in ['chatgpt','claude','generic']]
required += ['assets/templates/' + n + '.md' for n in ['README','project','tasks','risks-decisions','status','handoff']]
errors = []
for name in required:
    if not (root / name).is_file(): errors.append('Missing: ' + name)
entry = (root / 'SKILL.md').read_text(encoding='utf-8-sig')
if not re.match(r'---\s*\nname: universal-ai-project-manager\ndescription: .+\nmetadata:\n  version: "1.0.0"\n---', entry): errors.append('Unexpected metadata')
for p in root.rglob('*.md'):
    text = p.read_text(encoding='utf-8-sig')
    for target in re.findall(r'\]\(([^)]+)\)', text):
        if '://' in target or target.startswith('#'): continue
        dest = (p.parent / target.split('#')[0]).resolve()
        if not dest.is_relative_to(root) or not dest.is_file(): errors.append('Invalid link: ' + str(p.relative_to(root)) + ': ' + target)
    if re.search(r'[A-Za-z]:\\|/Users/|/home/', text): errors.append('Machine-specific path: ' + str(p))
if errors:
    raise SystemExit('\n'.join(errors))
print('PASS: required files, metadata, local links, portable paths')
