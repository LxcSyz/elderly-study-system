"""Audit a Git snapshot without printing secret values. Read-only with respect to Git."""
import argparse
from collections import Counter
import io
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1]
TEXT = {'.java', '.js', '.mjs', '.py', '.ps1', '.sh', '.yml', '.yaml', '.json',
        '.xml', '.md', '.properties', '.gradle', '.example', '.sql', '.txt', '.html', '.css'}
KEY = re.compile(rb'\bsk-[A-Za-z0-9_-]{20,}\b')
YAML_SECRET = re.compile(rb'^\s*(?:secret|api[-_]key|jdbc[-_]password|password):\s*(.*?)\s*$', re.M | re.I)

def git(*args, data=None):
    return subprocess.check_output(['git', *args], input=data, cwd=ROOT)

def paths(*args):
    return [p.decode('utf-8') for p in git(*args, '-z').split(b'\0') if p]

def credential_findings(path, data):
    findings = []
    if KEY.search(data): findings.append({'path': path, 'rule': 'api-key-literal'})
    if Path(path).suffix.lower() in {'.yml', '.yaml'}:
        for match in YAML_SECRET.finditer(data):
            value = match.group(1).strip().strip(b'\'"')
            if value and not value.startswith((b'${', b'#')):
                findings.append({'path': path, 'rule': 'yaml-secret-literal'})
                break
    return findings

def text_file(path):
    return Path(path).suffix.lower() in TEXT or Path(path).name in {'.gitignore', '.env.example'}

def audit(worktree=False, history=False):
    findings = []
    ignored = set(paths('ls-files', '-ci', '--exclude-standard'))
    if worktree:
        names = sorted(set(paths('ls-files', '--cached', '--others', '--exclude-standard')) - ignored)
        for name in names:
            file = ROOT / name
            if not file.is_file(): continue
            size = file.stat().st_size
            if size > 20 * 1024 * 1024: findings.append({'path': name, 'rule': 'large-file-over-20MiB'})
            if text_file(name) and size <= 2 * 1024 * 1024:
                findings.extend(credential_findings(name, file.read_bytes()))
    else:
        findings.extend({'path': p, 'rule': 'ignored-but-tracked'} for p in sorted(ignored))
        entries = []
        for record in git('ls-files', '--stage', '-z').split(b'\0'):
            if not record: continue
            metadata, name = record.split(b'\t', 1)
            mode, oid, stage = metadata.split()
            if stage != b'0':
                findings.append({'path': name.decode(), 'rule': 'unmerged-index'})
                continue
            entries.append((name.decode('utf-8'), oid.decode('ascii')))
        names = [name for name, _ in entries]
        ids = sorted({oid for _, oid in entries})
        sizes = {}
        if ids:
            output = git('cat-file', '--batch-check', data=('\n'.join(ids)+'\n').encode())
            sizes = {row.split()[0].decode(): int(row.split()[2]) for row in output.splitlines()}
        selected = {oid for name, oid in entries if text_file(name) and sizes[oid] <= 2*1024*1024}
        blobs = {}
        if selected:
            stream = io.BytesIO(git('cat-file', '--batch', data=('\n'.join(sorted(selected))+'\n').encode()))
            while True:
                header = stream.readline()
                if not header: break
                oid, kind, size = header.split()
                blobs[oid.decode()] = stream.read(int(size))
                stream.read(1)
        for name, oid in entries:
            if sizes[oid] > 20*1024*1024: findings.append({'path': name, 'rule': 'large-file-over-20MiB'})
            if oid in blobs: findings.extend(credential_findings(name, blobs[oid]))
    if history:
        config = 'backend/src/main/resources/application.yml'
        for commit in git('log', '--all', '--format=%H', '--', config).decode().splitlines():
            data = git('show', commit+':'+config)
            if credential_findings(config, data):
                findings.append({'path': config, 'rule': 'historical-config-credentials', 'commit': commit})
    return {'scope': 'worktree' if worktree else 'index', 'files': len(names), 'findings': findings}

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--worktree', action='store_true')
    parser.add_argument('--history', action='store_true', help='Also inspect historical main configuration revisions')
    parser.add_argument('--json-output', type=Path)
    args = parser.parse_args()
    result = audit(args.worktree, args.history)
    if args.json_output:
        args.json_output.parent.mkdir(parents=True, exist_ok=True)
        args.json_output.write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    summary = dict(Counter(item['rule'] for item in result['findings']))
    print(json.dumps({'scope': result['scope'], 'files': result['files'], 'issues': len(result['findings']), 'rules': summary}, ensure_ascii=False))
    raise SystemExit(1 if result['findings'] else 0)
