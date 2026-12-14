#!/usr/bin/env python3
"""Create-only remote integration candidate publication. Never merge or run PR code."""
import argparse
from contextlib import chdir
import hashlib
import json
import os
import re
import subprocess
import tempfile
from pathlib import Path
import prepare_integration_candidate as helper

import tmm_repository_identity as identity
DASHBOARD=975
READY="status: ready-for-integration"
BLOCK=re.compile(r"<!--\s*tyr-integration\s*\n(.*?)\n\s*-->",re.S)
SHA=re.compile(r"[0-9a-f]{40}")
TARGETS={"dev/progression","test/full-integration","dev/art"}

def parse(command):
    parts=command.split()
    if len(parts)<4 or len(parts)>8 or parts[0]!="/integration-publish" or parts[1] not in TARGETS or not SHA.fullmatch(parts[2]):
        raise ValueError("invalid publication command")
    pairs=[]
    for item in parts[3:]:
        if not re.fullmatch(r"[1-9][0-9]{0,8}:[0-9a-f]{40}",item): raise ValueError("invalid member")
        n,h=item.split(":");pairs.append((int(n),h))
    if not 1<=len(pairs)<=5 or len({n for n,h in pairs})!=len(pairs) or len({h for n,h in pairs})!=len(pairs):
        raise ValueError("duplicate or excessive members")
    return parts[1],parts[2],pairs

def branch_name(target,base,pairs):
    key=hashlib.sha256(json.dumps([target,base,pairs],separators=(",",":")).encode()).hexdigest()[:16]
    return "integration/candidate/"+target.replace("/","-")+"-"+key

def api(path):
    return json.loads(subprocess.check_output(["gh","api","repos/"+identity.environment_repository(os.environ)+path],timeout=60))

def check_live(target,base,pairs,read=api,*,repo):
    identity.owner_tuple(repo)
    if read("/git/ref/heads/"+target)["object"]["sha"]!=base:
        raise ValueError("target advanced")
    for n,h in pairs:
        p=read("/pulls/"+str(n))
        if p["state"]!="open" or p["draft"] or p["base"]["ref"]!=target or p["head"]["sha"]!=h or not identity.repository_matches(p["head"].get("repo")) or p["head"]["repo"]["full_name"]!=repo:
            raise ValueError("member not current/open/same-repo: "+str(n))
        if READY not in {l["name"] for l in p.get("labels",[])}:
            raise ValueError("member lacks ready label: "+str(n))
        blocks=BLOCK.findall(p.get("body") or "")
        if len(blocks)!=1: raise ValueError("missing exact handoff")
        x=json.loads(blocks[0])
        if not isinstance(x,dict) or set(x)!={"schema","head","target","writer","depends_on","acceptance","scope"} or type(x["schema"]) is not int or x["schema"]!=1 or x["head"]!=h or x["target"]!=target:
            raise ValueError("stale handoff")
        if any(not isinstance(x[k],str) or not x[k].strip() for k in ("writer","acceptance","scope")): raise ValueError("invalid handoff")
        deps=x["depends_on"]
        if not isinstance(deps,list) or any(type(d) is not int or d<=0 or d==n for d in deps) or len(set(deps))!=len(deps):
            raise ValueError("invalid dependency list")
        for d in deps:
            if not read("/pulls/"+str(d))["merged"]: raise ValueError("unmerged dependency "+str(d))
        # Every member must have completed source work; final combined checks
        # remain separately required on the actual candidate PR.
    return True

def reject_workflows(base,candidate):
    # GitHub's workflow write permission is intentionally not required.
    paths=helper.git("diff","--name-only","-z",base,candidate).stdout.split("\0")
    if any(p.startswith(".github/workflows/") for p in paths): raise ValueError("workflow changes need a separate reviewed publication route")

def publication_command(event, env):
    repo=identity.command_repository(event,env)
    comment=event["comment"]
    if (event.get("action")!="created" or event["issue"]["number"]!=DASHBOARD
        or event["issue"].get("pull_request") or not identity.authorized_comment(repo,comment)
        or not identity.human(event.get("sender")) or env.get("GITHUB_ACTOR")!=identity.HUMAN_LOGIN
        or env.get("GITHUB_ACTOR_ID")!=str(identity.HUMAN_ID) or env.get("GITHUB_RUN_ATTEMPT")!="1"):
        raise ValueError("owner dashboard publication command required")
    return comment["body"]


def prepare_verified(command, repo, read):
    """Common exact verification and local native construction; never push."""
    target,base,pairs=parse(command)
    branch=branch_name(target,base,pairs)
    check_live(target,base,pairs,read,repo=repo)
    if helper.tip("refs/remotes/origin/"+target)!=base: raise ValueError("fetched target stale")
    helper.git("config","user.name","TMM integration candidate")
    helper.git("config","user.email","integration-candidate@users.noreply.github.com")
    before=helper.tip("HEAD")
    if helper.git("status","--porcelain").stdout.strip(): raise ValueError("dirty trusted checkout")
    if len(pairs)==1:
        # Reconcile an isolated LOCAL ref at the original head. Never touch
        # the actual remote feature branch; publish under the candidate prefix.
        local="feature/native-publication-local"
        helper.git("update-ref","refs/heads/"+local,pairs[0][1],"0"*40)
        result=helper.prepare(target,base,pairs,"reconcile",local)
    else:
        result=helper.prepare(target,base,pairs,"batch",branch)
    result["branch"]=branch
    reject_workflows(base,result["candidate"])
    if helper.tip("HEAD")!=before or helper.git("status","--porcelain").stdout.strip(): raise ValueError("unexpected checkout change")
    check_live(target,base,pairs,read,repo=repo)
    return result


def preview_fixture(repo):
    """Synthetic PR metadata and real Git/Packwiz objects in a disposable repo."""
    from reconcile_packwiz_locks import render_index, digest
    from native_packwiz_merge import snapshot

    target="test/full-integration"
    with tempfile.TemporaryDirectory(prefix="tmm-publication-preview-") as tmp, chdir(tmp):
        helper.git("init","-b","main","--object-format=sha1")
        helper.git("config","user.name","Fixture")
        helper.git("config","user.email","fixture@example.invalid")
        helper.git("config","core.hooksPath","/dev/null")
        env=dict(os.environ,GIT_AUTHOR_DATE="2026-01-01T00:00:00Z",
                 GIT_COMMITTER_DATE="2026-01-01T00:00:00Z")
        def commit(message):
            index=render_index({"a.txt":{},"b.txt":{}},lambda name:Path(name).read_bytes())
            Path("index.toml").write_bytes(index)
            Path("pack.toml").write_text('name = "fixture"\n[index]\nfile = "index.toml"\nhash-format = "sha256"\nhash = "'+digest(index)+'"\n')
            helper.git("add","-A")
            subprocess.run(["git","commit","-m",message],env=env,check=True,capture_output=True)
            return helper.tip("HEAD")
        Path("a.txt").write_text("common a\n")
        Path("b.txt").write_text("common b\n")
        common=commit("common")
        Path("a.txt").write_text("target a\n")
        base=commit("target")
        helper.git("checkout","-b","feature/fixture",common)
        Path("b.txt").write_text("member b\n")
        head=commit("member")
        helper.git("checkout","main")
        helper.git("update-ref","refs/remotes/origin/"+target,base)
        login,uid,kind=identity.owner_tuple(repo)
        same_repo={"full_name":repo,"id":identity.REPOSITORY_ID,
                   "owner":{"login":login,"id":uid,"type":kind}}
        handoff={"schema":1,"head":head,"target":target,"writer":"fixture",
                 "depends_on":[2],"acceptance":"synthetic fixture","scope":"native Packwiz merge"}
        responses={"/git/ref/heads/"+target:{"object":{"sha":base}},
                   "/pulls/1":{"state":"open","draft":False,"base":{"ref":target},
                               "head":{"sha":head,"repo":same_repo},
                               "labels":[{"name":READY}],
                               "body":"<!-- tyr-integration\n"+json.dumps(handoff)+"\n-->"},
                   "/pulls/2":{"merged":True}}
        def read(path):
            return responses[path]  # no API or external fallback
        result=prepare_verified(f"/integration-publish {target} {base} 1:{head}",repo,read)
        candidate=result["candidate"]
        if (result["members"][0]["parents"]!=[head,base]
                or helper.git("show",candidate+":a.txt").stdout!="target a\n"
                or helper.git("show",candidate+":b.txt").stdout!="member b\n"
                or snapshot(candidate,{})[0]!={"a.txt":{},"b.txt":{}}
                or helper.git("remote").stdout.strip()
                or helper.git("show-ref","--verify","refs/heads/"+result["branch"],check=False).returncode==0):
            raise ValueError("native fixture evidence mismatch")
        result.update(fixture=True,published=False)
        return result


def main():
    p=argparse.ArgumentParser()
    p.add_argument("--preview",action="store_true")
    args=p.parse_args()
    e=os.environ
    repo=identity.environment_repository(e)
    if args.preview:
        if e["GITHUB_EVENT_NAME"]!="pull_request": raise ValueError("preview event required")
        result=preview_fixture(repo)
    else:
        event=json.loads(Path(e["GITHUB_EVENT_PATH"]).read_text())
        command=publication_command(event,e)
        target,base,pairs=parse(command)
        result=prepare_verified(command,repo,api)
        branch=result["branch"]
        candidate=result["candidate"]
    result.update(run_id=e["GITHUB_RUN_ID"],run_attempt=e["GITHUB_RUN_ATTEMPT"],published=False)
    out=Path(e["RUNNER_TEMP"])/"publication.json"
    if not args.preview:
        ref="refs/heads/"+branch
        # Empty lease is CREATE ONLY; never overwrite even an existing
        # candidate ref. No arbitrary remote, shared ref, deletion or PR write.
        url="https://github.com/"+repo+".git"
        helper.git("-c","credential.helper=","-c","credential.helper=!gh auth git-credential","push","--force-with-lease="+ref+":",url,candidate+":"+ref)
        if api("/git/ref/heads/"+branch)["object"]["sha"]!=candidate: raise ValueError("published ref readback mismatch")
        result["published"]=True
        try: check_live(target,base,pairs,repo=repo)
        except ValueError: result["stale_after_publish"]=True
    out.write_text(json.dumps(result,indent=2)+"\n")
    print(json.dumps(result,indent=2))
    if result.get("stale_after_publish"): raise ValueError("published isolated candidate became stale; do not open or merge PR")

if __name__=="__main__": main()
