#!/usr/bin/env bash
set -u

emit_chunks() {
  CAPTURE_FILE="$1" CAPTURE_PREFIX="$2" python3 - <<'PY'
import base64
import os
from pathlib import Path

data = Path(os.environ['CAPTURE_FILE']).read_bytes()
prefix = os.environ['CAPTURE_PREFIX']
if not data:
    print(f'::notice title=Capture::{prefix}EMPTY')
else:
    encoded = base64.b64encode(data).decode('ascii')
    # GitHub stores annotation messages up to 4096 characters.
    chunk_size = 2500
    chunks = [encoded[i:i + chunk_size] for i in range(0, len(encoded), chunk_size)]
    for index, chunk in enumerate(chunks, 1):
        print(f'::error title=Capture chunk {index} of {len(chunks)}::{prefix}:{chunk}')
    print(f'::notice title=Capture::{prefix}CHUNKS:{len(chunks)}')
PY
}

echo '::notice title=Spotless capture::DE_SPOTLESS_START'
./gradlew --build-cache --info --stacktrace spotlessApply > /tmp/de-spotless.log 2>&1
rc=$?
if (( rc != 0 )); then
  emit_chunks /tmp/de-spotless.log DE_SPOTLESS_LOG_B64
  echo "::notice title=Spotless capture::DE_SPOTLESS_RC:$rc"
  exit "$rc"
fi

git diff --binary > /tmp/de-spotless.diff
emit_chunks /tmp/de-spotless.diff DE_SPOTLESS_B64
exit 1
