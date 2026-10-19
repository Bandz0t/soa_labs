#!/usr/bin/env python3
"""Check HTTPS availability and byte-for-byte equality of the deployed Swagger UI."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import sys
import urllib.parse
import urllib.request


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url', default='https://se.ifmo.ru/~s409117/soa-lab1/')
    parser.add_argument('--output', type=Path)
    parser.add_argument('--timeout', type=float, default=30)
    args = parser.parse_args()
    base = args.url.rstrip('/') + '/'
    if urllib.parse.urlparse(base).scheme != 'https':
        parser.error('An HTTPS documentation URL is required')
    root = Path(__file__).resolve().parents[1] / 'swagger-ui'
    results = []
    try:
        with urllib.request.urlopen(base, timeout=args.timeout) as response:
            if response.status != 200 or response.read() != (root / 'index.html').read_bytes():
                raise ValueError('Index is unavailable or differs from local index.html')
        for file in sorted(root.rglob('*')):
            relative = file.relative_to(root)
            if not file.is_file() or any(part.startswith('.') for part in relative.parts):
                continue
            name = relative.as_posix()
            request = urllib.request.Request(base + urllib.parse.quote(name),
                                             headers={'Cache-Control': 'no-cache'})
            with urllib.request.urlopen(request, timeout=args.timeout) as response:
                data = response.read()
                if response.status != 200 or data != file.read_bytes():
                    raise ValueError(f'{name}: HTTP error or deployed file differs')
                git_sha = hashlib.sha1(b'blob ' + str(len(data)).encode() + b'\x00' + data).hexdigest()
                results.append({'file': name, 'status': response.status, 'bytes': len(data),
                                'contentType': response.headers.get('Content-Type'),
                                'sha256': hashlib.sha256(data).hexdigest(), 'gitBlobSha': git_sha})
        report = {'checkedAtUTC': datetime.now(timezone.utc).isoformat(), 'url': base,
                  'resources': results, 'allMatchLocalSnapshot': True}
        if args.output:
            args.output.parent.mkdir(parents=True, exist_ok=True)
            args.output.write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8')
        print(f'PASS: HTTPS index and {len(results)} resources return 200; all files match local snapshot')
        return 0
    except Exception as error:
        print(f'FAIL: {error}', file=sys.stderr)
        return 1


if __name__ == '__main__':
    raise SystemExit(main())
