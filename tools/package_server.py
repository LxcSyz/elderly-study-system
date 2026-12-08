"""Create a server kit from an explicit allow-list; never bundles local configuration or user data."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import tarfile
from datetime import datetime, timezone
import uuid
import zipfile

ROOT = Path(__file__).resolve().parents[1]

def package(jar, frontend, output):
    jar = jar.resolve(strict=True)
    frontend = frontend.resolve(strict=True)
    if not (frontend / 'index.html').is_file():
        raise ValueError('Frontend dist/index.html is missing')
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        if 'BOOT-INF/classes/db/migration/V1__base_schema.sql' not in names:
            raise ValueError('Backend jar is outdated: V1 migration missing')
        if 'BOOT-INF/classes/com/elderly/config/InitialAdminBootstrap.class' not in names:
            raise ValueError('Backend jar is outdated: admin bootstrap missing')
        if any('application-local.yml' in name for name in names):
            raise ValueError('Backend jar contains private development configuration')
    files = [(jar, 'backend.jar')]
    for file in sorted(frontend.rglob('*')):
        if file.is_file():
            if not file.resolve().is_relative_to(frontend):
                raise ValueError('Frontend asset escapes dist')
            files.append((file, 'frontend/' + file.relative_to(frontend).as_posix()))
    for file in sorted((ROOT / 'deploy').iterdir()):
        if file.is_file() and (file.name.endswith(('.example', '.service', '.timer', '.sh'))
                              or file.name in ('jvm.options', 'seed-assets.json', 'application-tts-http.yml')):
            files.append((file, 'deploy/' + file.name))
    for name in ['server-deployment.md', 'tts-deployment.md', 'first-deployment.md']:
        files.append((ROOT / 'docs' / name, 'docs/' + name))
    files.append((ROOT / 'docs/first-deployment.md', 'README.md'))
    assets = json.loads((ROOT / 'deploy/seed-assets.json').read_text(encoding='utf-8'))
    for uri in assets:
        relative = PurePosixPath(uri.lstrip('/'))
        if '..' in relative.parts or not relative.is_relative_to('uploads/images'):
            raise ValueError('Invalid seed asset manifest entry')
        choices = [ROOT / 'assets/seed' / str(relative), ROOT / str(relative), ROOT / 'backend' / str(relative)]
        file = next((p for p in choices if p.is_file()), None)
        if file is None or not any(file.resolve().is_relative_to(root) for root in [ROOT/'assets/seed/uploads', ROOT/'uploads', ROOT/'backend/uploads']):
            raise ValueError('Seed asset is missing or escapes upload directory: ' + uri)
        files.append((file, relative.as_posix()))
    output.mkdir(parents=True, exist_ok=True)
    name = 'elderly-study-' + datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ') + '-' + uuid.uuid4().hex[:6] + '.tar.gz'
    archive = output / name
    partial = archive.with_name(name + '.partial')
    with tarfile.open(partial, 'w:gz') as tar:
        for source, destination in files:
            tar.add(source, arcname=destination, recursive=False)
    partial.replace(archive)
    hasher = hashlib.sha256()
    with archive.open('rb') as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b''):
            hasher.update(chunk)
    digest = hasher.hexdigest()
    archive.with_name(name + '.sha256').write_text(digest + '  ' + name + '\n', encoding='utf-8')
    print(json.dumps({'archive': str(archive.resolve()), 'sha256': digest, 'files': len(files), 'seedAssets': len(assets)}, ensure_ascii=False))

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--backend-jar', type=Path, required=True)
    parser.add_argument('--frontend-dist', type=Path, default=ROOT/'frontend/dist')
    parser.add_argument('--output', type=Path, default=ROOT/'work/releases')
    args = parser.parse_args()
    package(args.backend_jar, args.frontend_dist, args.output)
