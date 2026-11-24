"""Verify that a public source archive contains the complete publishable project."""
import argparse
import json
from pathlib import PurePosixPath
import sys
import zipfile


REQUIRED_COMPONENTS = {
    'backend API and TTS adapter': (
        'backend/src/main/java/com/elderly/controller/TtsController.java',
        'backend/src/main/java/com/elderly/util/ChatTtsUtil.java',
    ),
    'frontend and TTS player': (
        'frontend/src/components/TtsPlayer.vue',
        'frontend/tests/ttsPlayer.test.mjs',
    ),
    'Spark analysis and regression tests': (
        'spark-analysis/pom.xml',
        'spark-analysis/src/main/java/com/elderly/spark/AnalysisJobMain.java',
        'spark-analysis/src/test/java/com/elderly/spark/SparkRegressionTest.java',
    ),
    'independent ChatTTS service': (
        'tools/tts_server.py',
        'tools/tts_bridge.js',
        'tools/package.json',
    ),
    'TTS deployment instructions': (
        'deploy/chattts.service',
        'deploy/application-tts-http.yml',
        'docs/tts-deployment.md',
    ),
}

FORBIDDEN_PARTS = {
    '.git', '__pycache__', '.gradle', '.idea', 'build', 'dist', 'logs',
    'node_modules', 'spark-tmp', 'target', 'uploads', 'work',
}


def inspect_archive(archive_path):
    with zipfile.ZipFile(archive_path) as archive:
        names = [item.filename for item in archive.infolist() if not item.is_dir()]
    invalid = []
    for name in names:
        path = PurePosixPath(name)
        if path.is_absolute() or '..' in path.parts or any(part in FORBIDDEN_PARTS for part in path.parts):
            invalid.append(name)
    available = set(names)
    missing = {label: [name for name in files if name not in available]
               for label, files in REQUIRED_COMPONENTS.items()}
    missing = {label: files for label, files in missing.items() if files}
    return {'files': len(names), 'components': sorted(REQUIRED_COMPONENTS),
            'missing': missing, 'forbidden': sorted(invalid)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('archive', help='Public source ZIP created by prepare_public_release.py')
    args = parser.parse_args()
    try:
        result = inspect_archive(args.archive)
    except (OSError, zipfile.BadZipFile) as error:
        print('Cannot read archive: ' + str(error), file=sys.stderr)
        return 2
    print(json.dumps(result, ensure_ascii=False))
    return 1 if result['missing'] or result['forbidden'] else 0


if __name__ == '__main__':
    raise SystemExit(main())
