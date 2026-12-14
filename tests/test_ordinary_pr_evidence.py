import unittest
from unittest.mock import patch
from pathlib import Path
import sys
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
import ordinary_pr_evidence as m
import tmm_repository_identity as identity


def repository(repo=identity.PERSONAL_REPO):
    login, uid, kind = identity.owner_tuple(repo)
    return {"full_name":repo,"id":identity.REPOSITORY_ID,"owner":{"login":login,"id":uid,"type":kind}}

class EvidenceTests(unittest.TestCase):
    def setUp(self):
        self.base="a"*40;self.head="b"*40;self.candidate="c"*40;self.tree="d"*40
        self.log=(f"2026-12-01T15:00:00.0Z HEAD is now at {self.candidate[:7]} Merge {self.head} into {self.base}\n"
                  f"2026-12-01T15:00:00.1Z [command]/usr/bin/git log -1 --format=%H\n"
                  f"2026-12-01T15:00:00.2Z {self.candidate}\n").encode()
        self.pr={"number":42,"state":"open","draft":False,"mergeable":True,
                 "base":{"ref":m.TARGET},"head":{"sha":self.head,"repo":repository()},"merge_commit_sha":self.candidate}
    def test_checkout(self):
        self.assertTrue(m.checkout_matches(self.log,self.candidate,self.base,self.head))
        self.assertFalse(m.checkout_matches(self.log,self.candidate,"e"*40,self.head))
        self.assertFalse(m.checkout_matches(self.log.splitlines()[0],self.candidate,self.base,self.head))
        self.assertFalse(m.checkout_matches(b"cache="+self.candidate.encode(),self.candidate,self.base,self.head))
    def test_exact_candidate(self):
        def api(path):return {"tree":{"sha":self.tree},"parents":[{"sha":self.base},{"sha":self.head}]}
        self.assertEqual(m.exact_candidate(self.pr,{m.TARGET:self.base},api)["tree"],self.tree)
        with self.assertRaises(ValueError):m.exact_candidate(self.pr,{m.TARGET:"e"*40},api)
    def test_org_candidate_identity(self):
        self.pr["head"]["repo"]=repository(identity.ORG_REPO)
        def api(path):return {"tree":{"sha":self.tree},"parents":[{"sha":self.base},{"sha":self.head}]}
        self.assertEqual(m.exact_candidate(self.pr,{m.TARGET:self.base},api)["tree"],self.tree)
        self.pr["head"]["repo"]["id"]=1
        with self.assertRaises(ValueError):m.exact_candidate(self.pr,{m.TARGET:self.base},api)

    def test_run_outcomes(self):
        snap={"base":self.base,"head":self.head,"candidate":self.candidate}
        run={"id":1,"run_attempt":2,"status":"completed","conclusion":"success"}
        jobs=[{"id":3,"name":"compile-and-test","conclusion":"success"}]
        def api(path,binary=False):
            return self.log if binary else {"jobs":jobs}
        self.assertEqual(m.check_run(run,snap,api)["jobs"],["compile-and-test"])
        jobs.append({"id":4,"name":"other","conclusion":"failure"})
        self.assertIsNone(m.check_run(run,snap,api))
    def test_full_scope(self):
        runs=[{"id":i+10,"run_attempt":1,"path":".github/workflows/"+p,"event":"pull_request","head_sha":self.head,
               "head_repository":repository(),"status":"completed","conclusion":"success"} for i,p in enumerate(m.MONK_POLICY)]
        lookup={r["id"]:p for r,p in zip(runs,m.MONK_POLICY)}
        def api(path,binary=False):
            if path.startswith("/git/commits/"):return {"tree":{"sha":self.tree},"parents":[{"sha":self.base},{"sha":self.head}]}
            if path.startswith("/pulls/42/files"):return [{"filename":p,"status":"modified"} for p in m.MONK_PATHS]
            if path=="/pulls/42":return self.pr
            if path.startswith("/git/ref/heads/"):return {"object":{"sha":self.base}}
            if path.startswith("/actions/runs?"):return {"workflow_runs":runs}
            if path.startswith("/contents/"):
                p=path.split("/")[-1].split("?")[0]
                return {"sha":m.POLICY_BLOBS[p]}
            raise AssertionError(path)
        def checked(run,snap,api):
            p=lookup[run["id"]];return {"run":run["id"],"attempt":1,"jobs":list(m.MONK_POLICY[p][0]),"skipped":list(m.MONK_POLICY[p][1])}
        with patch.object(m,"check_run",side_effect=checked):
            self.assertTrue(m.observe(self.pr,{m.TARGET:self.base},api)["known_monk_coverage"])
            runs[0]["conclusion"]="failure"
            self.assertFalse(m.observe(self.pr,{m.TARGET:self.base},api)["known_monk_coverage"])

if __name__=="__main__":unittest.main()
