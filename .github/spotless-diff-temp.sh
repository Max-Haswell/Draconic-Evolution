#!/usr/bin/env bash
set -euo pipefail

./gradlew --build-cache --info --stacktrace spotlessApply
git diff --binary > /tmp/de-spotless.diff
python3 - <<'PY'
import base64
from pathlib import Path

data = Path('/tmp/de-spotless.diff').read_bytes()
if not data:
    print('::error title=Spotless diff::DE_SPOTLESS_EMPTY')
else:
    encoded = base64.b64encode(data).decode('ascii')
    # GitHub stores annotation messages up to 4096 characters; keep each chunk below that limit.
    chunk_size = 2500
    chunks = [encoded[i:i + chunk_size] for i in range(0, len(encoded), chunk_size)]
    for index, chunk in enumerate(chunks, 1):
        print(f'::error title=Spotless diff chunk {index} of {len(chunks)}::DE_SPOTLESS_B64:{chunk}')
    print(f'::notice title=Spotless diff::DE_SPOTLESS_CHUNKS:{len(chunks)}')
PY
exit 1
