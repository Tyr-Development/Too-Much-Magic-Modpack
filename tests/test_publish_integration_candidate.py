import json
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
import publish_integration_candidate as p
import tmm_repository_identity as identity

HUMAN={"login":identity.HUMAN_LOGIN,"id":identity.HUMAN_ID,"type":"User"}
def repository(repo=identity.PERSONAL_REPO):
    login,uid,kind=identity.owner_tuple(repo)
    return {"full_name":repo,"id":identity.REPOSITORY_ID,"owner":{"login":login,"id":uid,"type":kind}}
class PublicationTests(unittest.TestCase):
    def setUp(self):
        self.b="a"*40; self.h="b"*40
        self.pairs=[(972,self.h)]
        self.x={"schema":1,"head":self.h,"target":"dev/progression","writer":"reviewer","depends_on":[1],"acceptance":"#2","scope":"reviewed"}
        self.pr={"state":"open","draft":False,"base":{"ref":"dev/progression"},"head":{"sha":self.h,"repo":repository()},"labels":[{"name":p.READY}]}
        self.pr["body"]="<!-- tyr-integration\n"+json.dumps(self.x)+"\n-->"
    def api(self,path):
        if path.startswith("/git/ref/"):return {"object":{"sha":self.b}}
        if path=="/pulls/972":return self.pr
        if path=="/pulls/1":return {"merged":True}
        raise AssertionError(path)
    def test_publication_exact_human_and_current_destination(self):
        from copy import deepcopy
        import os
        from unittest.mock import patch
        for repo in (identity.PERSONAL_REPO,identity.ORG_REPO):
            login,uid,_=identity.owner_tuple(repo)
            env={"GITHUB_REPOSITORY":repo,"GITHUB_REPOSITORY_ID":str(identity.REPOSITORY_ID),
                 "GITHUB_REPOSITORY_OWNER":login,"GITHUB_REPOSITORY_OWNER_ID":str(uid),
                 "GITHUB_EVENT_NAME":"issue_comment","GITHUB_REF":"refs/heads/main",
                 "GITHUB_ACTOR":identity.HUMAN_LOGIN,"GITHUB_ACTOR_ID":str(identity.HUMAN_ID),"GITHUB_RUN_ATTEMPT":"1"}
            body="/integration-publish dev/progression "+self.b+" 972:"+self.h
            event={"action":"created","repository":repository(repo),"issue":{"number":975},
                   "comment":{"user":dict(HUMAN),"author_association":"OWNER" if repo==identity.PERSONAL_REPO else "MEMBER","body":body},
                   "sender":dict(HUMAN)}
            self.assertEqual(p.publication_command(event,env),body)
            with patch.dict(os.environ,env,clear=True),patch.object(p.subprocess,"check_output",return_value=b"{}") as call:
                p.api("/pulls/972")
                self.assertEqual(call.call_args.args[0],["gh","api","repos/"+repo+"/pulls/972"])
            for path,value in [(("repository","id"),1),(("repository","owner","id"),1),(("comment","user","id"),1),(("sender","id"),1),(("comment","author_association"),"COLLABORATOR"),(("issue","number"),1),(("action",),"edited")]:
                e=deepcopy(event); node=e
                for key in path[:-1]:node=node[key]
                node[path[-1]]=value
                with self.assertRaises(ValueError):p.publication_command(e,env)
            with self.assertRaises(ValueError):p.publication_command(event,dict(env,GITHUB_RUN_ATTEMPT="2"))
            self.pr["head"]["repo"]=repository(repo)
            self.assertTrue(p.check_live("dev/progression",self.b,self.pairs,self.api,repo=repo))
            self.pr["head"]["repo"]["id"]=1
            with self.assertRaises(ValueError):p.check_live("dev/progression",self.b,self.pairs,self.api,repo=repo)
            self.pr["head"]["repo"]=repository(identity.ORG_REPO if repo==identity.PERSONAL_REPO else identity.PERSONAL_REPO)
            with self.assertRaises(ValueError):p.check_live("dev/progression",self.b,self.pairs,self.api,repo=repo)

    def test_parse(self):
        cmd="/integration-publish dev/progression "+self.b+" 972:"+self.h
        self.assertEqual(p.parse(cmd),("dev/progression",self.b,self.pairs))
        for bad in (cmd+" 972:"+self.h,cmd.replace("dev/progression","main"),cmd+" --force",cmd.replace(self.h,"HEAD")):
            with self.assertRaises(ValueError):p.parse(bad)
        self.assertTrue(p.branch_name("dev/progression",self.b,self.pairs).startswith("integration/candidate/dev-progression-"))
    def test_leases(self):
        self.assertTrue(p.check_live("dev/progression",self.b,self.pairs,self.api,repo=identity.PERSONAL_REPO))
        self.pr["draft"]=True
        with self.assertRaises(ValueError):p.check_live("dev/progression",self.b,self.pairs,self.api,repo=identity.PERSONAL_REPO)
        self.assertTrue(p.check_live("dev/progression",self.b,self.pairs,self.api,rehearsal=True,repo=identity.PERSONAL_REPO))
        self.pr["draft"]=False
        self.pr["labels"]=[]
        with self.assertRaises(ValueError):p.check_live("dev/progression",self.b,self.pairs,self.api,repo=identity.PERSONAL_REPO)
        self.pr["head"]["sha"]="e"*40
        with self.assertRaises(ValueError):p.check_live("dev/progression",self.b,self.pairs,self.api,rehearsal=True,repo=identity.PERSONAL_REPO)
    def test_dependency(self):
        def api(path):
            return {"merged":False} if path=="/pulls/1" else self.api(path)
        with self.assertRaisesRegex(ValueError,"unmerged dependency"):p.check_live("dev/progression",self.b,self.pairs,api,repo=identity.PERSONAL_REPO)
if __name__=="__main__":unittest.main()
