"""Extrae exclusivamente certificados PUBLICOS y su licencia. No obtiene claves privadas."""
from pathlib import Path
import hashlib, json, re, urllib.request

REV='d8233ce3fe18ae57031a670c0c23677426733830'
BASE=f'https://raw.githubusercontent.com/j-kaltes/Juggluco/{REV}/'
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/resources/juggluco'
source='Common/src/dex/java/tk/glucodata/DexGattCallback.java'
def fetch(path): return urllib.request.urlopen(BASE+path,timeout=30).read()
java=fetch(source)
block=re.search(r'byte\[\]\[\]\s+certs\s*=\s*(.*?);',java.decode(),re.S).group(1)
certs=[bytes(int(x,16) for x in re.findall(r'0x([0-9a-fA-F]{1,2})\b',part)) for part in re.findall(r'\{([^{}]+)\}',block)]
assert len(certs)==2 and all(128<len(c)<4096 for c in certs)
files={'client-0.der':certs[0],'client-1.der':certs[1], 'LICENSE.txt':fetch('Common/src/main/cpp/LICENSE.txt')}
OUT.mkdir(parents=True,exist_ok=True)
for name,data in files.items(): (OUT/name).write_bytes(data)
manifest={'repository':'https://github.com/j-kaltes/Juggluco','revision':REV,
          'source':source,'sourceSha256':hashlib.sha256(java).hexdigest(),
          'files':{name:{'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()} for name,data in files.items()}}
(OUT/'provenance.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print('Certificados públicos importados:',*[len(c) for c in certs],'; sin claves privadas.')
