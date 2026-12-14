#!/usr/bin/env python3
"""Read-only bounded GitHub API diagnostic; never print tokens or raw bodies."""
import json
import os
import re
import urllib.error
import urllib.request

def classify(code, headers, body):
    message=str(body.get("message","")).lower() if isinstance(body,dict) else ""
    if code in (403,429):
        if headers.get("X-RateLimit-Remaining")=="0" or "api rate limit exceeded" in message:
            return "primary-rate-limit"
        if code==429 or headers.get("Retry-After") or "secondary rate limit" in message or "abuse detection" in message:
            return "secondary-rate-limit"
        if "resource not accessible" in message or "permission" in message:
            return "permission-denied"
    return "other-http-error"

def evidence(headers):
    return {k:headers[k] for k in ("X-RateLimit-Limit","X-RateLimit-Remaining","X-RateLimit-Reset","X-RateLimit-Resource","Retry-After","X-GitHub-Request-Id")
            if headers.get(k) and re.fullmatch(r"[A-Za-z0-9:_.-]{1,128}",headers[k])}

def inspect(url, token):
    req=urllib.request.Request(url,headers={"Authorization":"Bearer "+token,"Accept":"application/vnd.github+json","X-GitHub-Api-Version":"2022-11-28","User-Agent":"TMM-integration-api-health"})
    try:
        with urllib.request.urlopen(req,timeout=20) as resp:
            result={"status":resp.status,"headers":evidence(resp.headers)}
            if url.endswith("/rate_limit"):
                data=json.load(resp)
                result["resources"]={k:{x:v[x] for x in ("limit","remaining","reset","used") if type(v.get(x)) is int} for k,v in data["resources"].items() if k in ("core","search","graphql")}
            return result
    except urllib.error.HTTPError as e:
        try: body=json.loads(e.read(8192))
        except (ValueError,OSError): body={}
        return {"status":e.code,"classification":classify(e.code,e.headers,body),"headers":evidence(e.headers)}
    except (OSError,ValueError) as e:
        return {"status":"unavailable","classification":type(e).__name__}

def main():
    from tmm_repository_identity import environment_repository
    repo=environment_repository(os.environ)
    token=os.environ["GITHUB_TOKEN"]
    root="https://api.github.com"
    report={"rate_limit":inspect(root+"/rate_limit",token)}
    remaining=report["rate_limit"].get("resources",{}).get("core",{}).get("remaining")
    if remaining==0:
        report["probe"]="skipped: primary core budget exhausted; do not retry"
    else:
        report["donor_manifest"]=inspect(root+"/repos/"+repo+"/contents/manifest/integration-sources.json?ref=test%2Ffull-integration",token)
        if report["donor_manifest"]["status"]==200:
            report["pr_files"]=inspect(root+"/repos/"+repo+"/pulls/992/files?per_page=1",token)
    print(json.dumps(report,indent=2))
    with open(os.environ["GITHUB_STEP_SUMMARY"],"a",encoding="utf-8") as f:
        f.write("## API observation (not a lifecycle pass)\n\n"+json.dumps(report,indent=2)+"\n")
    # Diagnostic succeeds if it produced an observation; no gate is replaced.
if __name__=="__main__":main()
