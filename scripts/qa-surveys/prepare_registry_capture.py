"""Stage/clean explicit read-only registry capture; never launch or send game commands."""
import argparse
import hashlib
import json
from pathlib import Path

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--minecraft',type=Path,required=True);p.add_argument('--cleanup',action='store_true')
    a=p.parse_args();mc=a.minecraft.resolve();root=Path(__file__).resolve().parent
    files={mc/'kubejs/server_scripts/zz_tmm_registry_capture.js':(root/'server_scripts/tmm_registry_capture.js').read_bytes(),
           mc/'kubejs/config/tmm-surveys.json':b'{"enabled":true}\n'}
    raw=(mc.parent/'BUILD-MANIFEST.json').read_bytes();manifest=json.loads(raw)
    build={k:manifest.get(k) for k in ('integration_commit','baseline_sha','expected_client_mod_count')}
    build['manifest_sha256']=hashlib.sha256(raw).hexdigest()
    files[mc/'kubejs/config/tmm-survey-build.json']=(json.dumps(build,indent=2)+'\n').encode()
    receipt=mc/'kubejs/config/tmm-registry-stage-receipt.json'
    if a.cleanup:
        recorded=json.loads(receipt.read_text(encoding='utf-8'))
        # Verify all files before removing any; refuse to remove independently modified content.
        for relative,sha in recorded.items():
            target=(mc/relative).resolve()
            if not target.is_relative_to(mc) or relative not in {p.relative_to(mc).as_posix() for p in files}:
                raise ValueError('Unsafe cleanup target')
            if target.exists() and hashlib.sha256(target.read_bytes()).hexdigest()!=sha:raise ValueError('Changed helper; inspect before cleanup')
        for relative in recorded:(mc/relative).unlink(missing_ok=True)
        receipt.unlink();print('Removed staged files; run /reload to unload in-memory helper.');return
    if receipt.exists() or any(p.exists() for p in files):raise ValueError('Existing helper/config: refusing overwrite')
    for path,content in files.items():path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(content)
    receipt.write_text(json.dumps({p.relative_to(mc).as_posix():hashlib.sha256(v).hexdigest() for p,v in files.items()},indent=2)+'\n',encoding='utf-8')
    print('Staged registry helper. In existing OP world run /reload then /tmm_registry_capture; cleanup afterward.')
if __name__=='__main__':main()
