import io
import json
import sys
import unittest
from pathlib import Path
from unittest.mock import patch
import zipfile

sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
import report_integration_status as m
import tmm_repository_identity as identity


def repository(repo):
    login, uid, kind = identity.owner_tuple(repo)
    return {"full_name":repo,"id":identity.REPOSITORY_ID,"owner":{"login":login,"id":uid,"type":kind}}

class StatusTests(unittest.TestCase):
    def setUp(self):
        self.base="a"*40; self.head="b"*40; self.merge="c"*40; self.tree="d"*40
        self.bases={t:self.base for t in m.TARGETS}
        self.run={"head_repository":repository(identity.PERSONAL_REPO),"id":12,"run_attempt":2,"conclusion":"success","status":"completed"}
        self.data={"schema":1,"run_id":"12","run_attempt":"2","target":"dev/progression","pr":"973",
                   "base":self.base,"head":self.head,"candidate":self.merge,"tree":self.tree,
                   "result":"success","identity":"success","metadata":"success","freshness":"success","progression":"success"}
        self.artifact={"id":13,"name":"candidate-dev-progression-"+self.base+"-"+self.head}
    def test_historical_and_current_same_id_runs(self):
        old = dict(self.run, head_branch="main", path=".github/workflows/"+m.QUEUE)
        new = dict(old, id=13, head_repository=repository(identity.ORG_REPO))
        spoof = dict(new, id=14, head_repository=dict(repository(identity.ORG_REPO), id=1))
        with patch.object(m,"api",return_value={"workflow_runs":[old,new,spoof]}):
            self.assertEqual(m.runs(m.QUEUE),[new,old])
        self.assertIn(identity.PERSONAL_REPO,m.run_line(old))
        self.assertIn(identity.ORG_REPO,m.run_line(new))

    def test_status_uses_current_api_not_historical_run_namespace(self):
        import os
        import subprocess
        env={"GITHUB_REPOSITORY":identity.ORG_REPO,"GITHUB_REPOSITORY_ID":str(identity.REPOSITORY_ID),
             "GITHUB_REPOSITORY_OWNER":identity.ORG_LOGIN,"GITHUB_REPOSITORY_OWNER_ID":str(identity.ORG_ID)}
        response=subprocess.CompletedProcess([],0,stdout=b"{}",stderr=b"")
        with patch.dict(os.environ,env,clear=True),patch.object(m.subprocess,"run",return_value=response) as call:
            self.assertEqual(m.api("/issues/975"),{})
            self.assertEqual(call.call_args.args[0],["gh","api","repos/"+identity.ORG_REPO+"/issues/975"])
            self.assertEqual(m.api("/issues/975",body={"body":"fixture"}),{})
            self.assertEqual(call.call_args.args[0],["gh","api","repos/"+identity.ORG_REPO+"/issues/975","--method","PATCH","--input","-"])
        with patch.dict(os.environ,{**env,"GITHUB_REPOSITORY_ID":"1"},clear=True),patch.object(m.subprocess,"run") as call:
            with self.assertRaises(ValueError):m.api("/issues/975")
            call.assert_not_called()

    def test_zip_strict(self):
        def zipped(name):
            buf=io.BytesIO()
            with zipfile.ZipFile(buf,"w") as z:z.writestr(name,'{"schema":1}')
            return buf.getvalue()
        self.assertEqual(m.read_zip(zipped("candidate.json"),"candidate.json"),{"schema":1})
        with self.assertRaises(ValueError):m.read_zip(zipped("../candidate.json"),"candidate.json")
    def mock_api(self,path):
        if path.startswith("/pulls/"):
            return {"state":"open","draft":False,"base":{"ref":"dev/progression"},"head":{"sha":self.head},"mergeable":True,"merge_commit_sha":self.merge}
        if path.startswith("/git/commits/"):
            return {"tree":{"sha":self.tree},"parents":[{"sha":self.base},{"sha":self.head}]}
        if "/jobs?" in path:
            return {"jobs":[{"name":"quick","conclusion":"success","steps":[{"name":n,"conclusion":"success"} for n in (
                "Verify the exact checkout and prospective parents","Repository metadata and quest checks","Reject stale candidate evidence","Combined Progression source/module checks")]}]}
        raise AssertionError(path)
    def test_receipt(self):
        with patch.object(m,"api",side_effect=self.mock_api),patch.object(m,"artifacts",return_value=[self.artifact]),patch.object(m,"artifact_json",return_value=self.data):
            self.assertIn("PASS / current","\n".join(m.receipt(self.run,self.bases)))
            self.bases["dev/progression"]="e"*40
            self.assertIn("PASS / STALE","\n".join(m.receipt(self.run,self.bases)))
            self.run["conclusion"]="failure"
            self.assertIn("NOT PASS / STALE","\n".join(m.receipt(self.run,self.bases)))
            self.data["run_attempt"]="1"
            with self.assertRaises(ValueError):m.receipt(self.run,self.bases)
    def test_job_corroboration(self):
        def bad(path):
            if "/jobs?" in path:return {"jobs":[]}
            return self.mock_api(path)
        with patch.object(m,"api",side_effect=bad),patch.object(m,"artifacts",return_value=[self.artifact]),patch.object(m,"artifact_json",return_value=self.data):
            self.assertIn("NOT PASS / current","\n".join(m.receipt(self.run,self.bases)))
    def test_older_queue_not_hidden(self):
        q=[dict(self.run,id=14,conclusion="failure"),self.run]
        with patch.object(m,"live_bases",return_value=self.bases),patch.object(m,"runs",side_effect=[q,[]]),patch.object(m,"queue_report",return_value=["snapshot"]),patch("ordinary_pr_evidence.summary",return_value=[]):
            out=m.collect()
            self.assertIn("Older successful inventory",out)
            self.assertIn("completed/failure",out)
    def test_queue_does_not_render_untrusted_prose(self):
        data={"schema":1,"read_only":True,"bases":self.bases,"rows":[{"pr":3,"target":"dev/progression","head":self.head,"draft":False,"handoff":{"scope":"untrusted"},"labels":["status: ready-for-integration"],"reasons":["@everyone untrusted","head checks pending/failed"],"head_checks":[]}]}
        with patch.object(m,"artifacts",return_value=[{"id":1,"name":"integration-queue"}]),patch.object(m,"artifact_json",return_value=data):
            text="\n".join(m.queue_report(self.run,self.bases))
            self.assertNotIn("untrusted",text)
            self.assertIn("unrecognized evidence",text)
            self.assertIn("#3",text)

    def test_skipped_selection_and_no_candidate(self):
        with patch.object(m,"api",return_value={"jobs":[{"name":"select","conclusion":"skipped"},{"name":"quick","conclusion":"skipped"}]}):
            self.assertIn("NOT SELECTED",m.receipt_absence(self.run))
        for step,label in (("success","NO CANDIDATE SELECTED"),("skipped","NO INVENTORY")):
            jobs=[{"name":"select","conclusion":"success","steps":[{"name":"Select one current exact snapshot","conclusion":step}]},{"name":"quick","conclusion":"skipped"}]
            with patch.object(m,"api",return_value={"jobs":jobs}):
                self.assertIn(label,m.receipt_absence(self.run))
    def test_missing_receipt_after_real_attempt(self):
        for outcome,label in (("success","EVIDENCE DEFECT"),("failure","ATTEMPT NOT PASS"),("cancelled","ATTEMPT NOT PASS")):
            with patch.object(m,"api",return_value={"jobs":[{"name":"select","conclusion":"success"},{"name":"quick","conclusion":outcome}]}):
                self.assertIn(label,m.receipt_absence(self.run))
        with patch.object(m,"artifacts",return_value=[]):
            with self.assertRaises(m.ReceiptUnavailable):m.receipt(self.run,self.bases)
    def test_invalid_parent_and_missing_job_proof(self):
        def bad(path):
            if path.startswith("/git/commits/"):
                return {"tree":{"sha":self.tree},"parents":[{"sha":"f"*40},{"sha":self.head}]}
            return self.mock_api(path)
        with patch.object(m,"api",side_effect=bad),patch.object(m,"artifacts",return_value=[self.artifact]),patch.object(m,"artifact_json",return_value=self.data):
            with self.assertRaisesRegex(ValueError,"parent mismatch"):m.receipt(self.run,self.bases)
        with patch.object(m,"api",return_value={"jobs":[]}):
            self.assertIn("UNKNOWN",m.receipt_absence(self.run))
    def test_next_actions_are_fixed_and_bounded(self):
        for reasons,action in ((["base snapshot stale"],"REFRESH"),(["dependency not merged"],"WAIT"),(["no verified current prospective merge"],"HOLD"),(["unrecognized evidence; review"],"HOLD"),(["shared paths require semantic review"],"REVIEW")):
            self.assertTrue(m.queue_next_action(reasons).startswith(action))

if __name__=="__main__":unittest.main()
