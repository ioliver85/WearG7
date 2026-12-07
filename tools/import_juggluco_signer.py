"""Import the public upstream shared signer, with the owner's explicit exception.

This is NOT a user or sensor secret. The owner approved its APK extractability
on 2026-11-03. Never print the scalar. See specs/009-certificate-pairing/exception.md.
"""
import hashlib
import json
from pathlib import Path
import re
import urllib.request

REV = 'd8233ce3fe18ae57031a670c0c23677426733830'
SOURCE = 'Common/src/main/cpp/dexcom/ecJPake.cpp'
raw = urllib.request.urlopen(f'https://raw.githubusercontent.com/j-kaltes/Juggluco/{REV}/{SOURCE}', timeout=30).read()
match = re.search(r'constexpr const uint8_t privbuf\[\]\s*=\s*\{([^}]+)\}', raw.decode())
assert match is not None
scalar = bytes(int(value, 16) for value in re.findall(r'0x([0-9a-fA-F]{1,2})\b', match.group(1)))
assert 1 <= len(scalar) <= 32
scalar = scalar.rjust(32, b'\x00')
out = Path(__file__).resolve().parents[1] / 'app/src/main/resources/juggluco'
(out / 'signing-scalar.bin').write_bytes(scalar)
(out / 'signer-provenance.json').write_text(json.dumps({
    'repository': 'https://github.com/j-kaltes/Juggluco', 'revision': REV,
    'source': SOURCE, 'sourceSha256': hashlib.sha256(raw).hexdigest(),
    'approval': 'specs/009-certificate-pairing/exception.md',
    'bytes': len(scalar),
}, indent=2) + '\n', encoding='utf-8')
print('Shared reference signer imported; no bytes printed.')
