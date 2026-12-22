"""Synthetic audit evidence checks, never certify an actual product release."""
import io
import json
from urllib.error import HTTPError
import sys
import tempfile
import unittest
from unittest.mock import patch
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"scripts"))
import verify_specialized_abi as v

class SpecializedAuditTest(unittest.TestCase):
    def test_variant_scope(self):
        self.assertEqual(v.scope("progression-e6b-ritual-abi","totemic")[1],["fenns_totemic"])
        with self.assertRaises(ValueError):
            v.scope("progression-e6b-ritual-abi","wrong")

    def test_reject_missing_drifted_or_failed_receipt(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"docs/qa").mkdir(parents=True)
            pin=root/"neovitae.pw.toml"
            pin.write_text('filename="neo.jar"\n[download]\nhash-format="sha512"\nhash="'+"a"*128+'"\n')
            source="b"*40
            key="progression-neo-well-damage-abi"
            record={"source_commit":source,"run":123,"job":456,"step":"Exact native audit",
                    "review_evidence":"https://github.com/Tyr-Development/Tyr-Progression/pull/13#issuecomment-1",
                    "providers":{"neovitae":{"filename":"neo.jar","hash-format":"sha512","hash":"a"*128}}}
            path=root/"docs/qa/provider-refresh-20261204.json"
            def write(receipt):
                path.write_text(json.dumps({"first_party_release_receipts":{"tyr_progression":{"specialized_abi":receipt}}}))
            def api(path):
                if path=="actions/runs/123":
                    return {"id":123,"head_sha":source,"status":"completed","conclusion":"success"}
                return {"id":456,"run_id":123,"status":"completed","conclusion":"success",
                        "steps":[{"name":"Exact native audit","conclusion":"success"}]}
            with patch.object(v,"verify_receipts",return_value={"tyr_progression":{"source_commit":source}}), patch.object(v,"pinned_paths",return_value={"neovitae":pin}):
                write({})
                with self.assertRaisesRegex(ValueError,"Missing exact"):
                    v.verify_record(root,key,api=api)
                write({key:record})
                v.verify_record(root,key,api=api)
                with self.assertRaisesRegex(ValueError,"not successful"):
                    v.verify_record(root,key,api=lambda _:{"id":123,"head_sha":"c"*40,"status":"completed","conclusion":"success"})
                pin.write_text(pin.read_text().replace("a"*128,"d"*128))
                with self.assertRaisesRegex(ValueError,"provider changed"):
                    v.verify_record(root,key,api=api)
    def test_replay_fails_closed_without_exact_source(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            (root/"docs/qa").mkdir(parents=True)
            (root/"docs/qa/provider-refresh-20261204.json").write_text(json.dumps({"first_party_release_receipts":{"tyr_progression":{}}}))
            with patch.object(v,"verify_receipts",return_value={"tyr_progression":{"source_commit":"b"*40}}):
                with self.assertRaisesRegex(ValueError,"Missing exact released-source replay"):
                    v.run_released_audit(root,"progression-neo-well-damage-abi")

    def test_replay_rejects_wrong_upgrade_bytes(self):
        with tempfile.TemporaryDirectory() as tmp:
            pin=Path(tmp)/"goety.pw.toml"
            pin.write_text('filename="goety-new.jar"\n[download]\nhash-format="sha512"\nhash="'+"a"*128+'"\n')
            record={"upgrades":{"goety":{"filename":"goety-new.jar","sha256":"b"*64}}}
            with patch.object(v,"verify_upgrade_evidence"), patch("download_mods.fetch_verified",return_value=b"wrong"):
                with self.assertRaisesRegex(ValueError,"Selected upgrade differs"):
                    v.replay_provider_bytes({"goety":pin},["goety"],record,"c"*40)
class ApiTransportTest(unittest.TestCase):
    ROUTE = "actions/runs/123"
    URL = "https://api.github.com/repos/Tyr-Development/Tyr-Progression/" + ROUTE

    def response(self, url=None):
        response = io.BytesIO(b'{"id":123}')
        response.geturl = lambda: url or self.URL
        return response

    def error(self, status, reason, headers=None):
        return HTTPError(self.URL, status, reason, headers or {}, io.BytesIO(b""))

    def test_token_and_fixed_route(self):
        with patch.object(v, "_API_TOKEN", "test-token"), patch.object(v, "urlopen", return_value=self.response()) as fetch:
            self.assertEqual(v.read_api(self.ROUTE), {"id":123})
            req = fetch.call_args.args[0]
            self.assertEqual(req.full_url, self.URL)
            self.assertEqual(req.get_method(), "GET")
            self.assertEqual(req.unredirected_hdrs["Authorization"], "Bearer test-token")
            self.assertNotIn("Authorization", req.headers)
            with self.assertRaisesRegex(ValueError, "route"):
                v.read_api("../other")
            self.assertEqual(fetch.call_count, 1)

    def test_token_denial_falls_back_to_public_metadata(self):
        with patch.object(v, "_API_TOKEN", "test-token"), patch.object(v, "urlopen", side_effect=[self.error(403, "Resource not accessible by integration"), self.response()]) as fetch:
            self.assertEqual(v.read_api(self.ROUTE), {"id":123})
            self.assertIsNone(fetch.call_args.args[0].get_header("Authorization"))
            self.assertEqual(fetch.call_count, 2)

    def test_bounded_retry_then_success(self):
        with patch.object(v, "_API_TOKEN", ""), patch.object(v, "urlopen", side_effect=[self.error(429, "Too Many Requests", {"Retry-After":"3"}), self.error(503, "Unavailable"), self.response()]) as fetch, patch.object(v.time, "sleep") as sleep:
            self.assertEqual(v.read_api(self.ROUTE), {"id":123})
            self.assertEqual(fetch.call_count, 3)
            self.assertEqual([c.args[0] for c in sleep.call_args_list], [3,4])

    def test_long_rate_limit_fails_closed_without_sleep(self):
        with patch.object(v, "_API_TOKEN", ""), patch.object(v, "urlopen", side_effect=self.error(403, "rate limit exceeded", {"X-RateLimit-Remaining":"0", "X-RateLimit-Reset":"1000"})) as fetch, patch.object(v.time, "time", return_value=100), patch.object(v.time, "sleep") as sleep:
            with self.assertRaisesRegex(ValueError, "bounded wait"):
                v.read_api(self.ROUTE)
            self.assertEqual(fetch.call_count, 1)
            sleep.assert_not_called()

    def test_no_retry_for_public_permission_error_or_redirect(self):
        with patch.object(v, "_API_TOKEN", ""), patch.object(v, "urlopen", side_effect=self.error(403, "Forbidden")) as fetch:
            with self.assertRaises(HTTPError):
                v.read_api(self.ROUTE)
            self.assertEqual(fetch.call_count, 1)
        with patch.object(v, "_API_TOKEN", ""), patch.object(v, "urlopen", return_value=self.response("https://example.invalid/")):
            with self.assertRaisesRegex(ValueError, "redirect"):
                v.read_api(self.ROUTE)

    def test_exhausted_transient_retries_fail_closed(self):
        with patch.object(v, "_API_TOKEN", ""), patch.object(v, "urlopen", side_effect=[self.error(503, "Unavailable") for _ in range(3)]) as fetch, patch.object(v.time, "sleep"):
            with self.assertRaises(HTTPError):
                v.read_api(self.ROUTE)
            self.assertEqual(fetch.call_count, 3)

if __name__=="__main__": unittest.main()
