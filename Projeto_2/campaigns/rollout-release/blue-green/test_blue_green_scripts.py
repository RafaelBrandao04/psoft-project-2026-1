"""Self-tests for Blue/Green deployment scripts and validation adapter (ISSUE-19 / #48)."""

from __future__ import annotations

from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest

REPO_ROOT = Path(__file__).resolve().parents[4]
P2 = REPO_ROOT / "Projeto_2"
BG_INFRA = P2 / "infra" / "rollout" / "blue-green"
BG_CAMPAIGN = P2 / "campaigns" / "rollout-release" / "blue-green"
CI_VAL = P2 / "ci" / "validation"

sys.path.insert(0, str(CI_VAL))
import test_validation_scripts as val_tests  # noqa: E402

sys.path.insert(0, str(P2 / "campaigns" / "common"))
from find_bash import find_bash  # noqa: E402

BASH = find_bash()


class BlueGreenScriptsTest(unittest.TestCase):
    def test_bash_syntax_all_blue_green_scripts(self) -> None:
        scripts = [
            BG_INFRA / "lib.sh",
            BG_INFRA / "stack-up.sh",
            BG_INFRA / "blue-green.sh",
            BG_CAMPAIGN / "run-blue-green.sh",
            BG_CAMPAIGN / "fake_swarm.sh",
            CI_VAL / "blue-green-validation.sh",
        ]
        for script in scripts:
            with self.subTest(script=script.name):
                res = subprocess.run([BASH, "-n", str(script)], capture_output=True, text=True, check=False)
                self.assertEqual(res.returncode, 0, msg=res.stderr)

    def test_lib_release_of_and_other_slot(self) -> None:
        cmd = (
            f'source "{BG_INFRA}/lib.sh"; '
            'echo "$(other_slot blue)|$(other_slot green)"; '
            'echo "$(release_of lms-authnusers:local)"; '
            'echo "$(release_of ghcr.io/rafaelbrandao04/lms-authnusers:0.0.1-abc1234@sha256:1234567890abcdef1234567890abcdef)"'
        )
        res = subprocess.run([BASH, "-c", cmd], capture_output=True, text=True, check=True)
        lines = res.stdout.strip().splitlines()
        self.assertEqual(lines[0], "green|blue")
        self.assertEqual(lines[1], "local")
        self.assertEqual(lines[2], "0.0.1-abc1234@1234567890ab")

    def test_render_active_slot_atomic_single_backend_and_dark_routers(self) -> None:
        cmd_single = f'source "{BG_INFRA}/lib.sh"; render_active_slot blue'
        out_single = subprocess.run([BASH, "-c", cmd_single], capture_output=True, text=True, check=True).stdout
        self.assertIn("authnusers-blue@swarm", out_single)
        self.assertNotIn("authnusers-green@swarm", out_single)
        self.assertNotIn("dark-authnusers-api", out_single)
        self.assertIn("public-authnusers-info", out_single)

        cmd_dark = f'source "{BG_INFRA}/lib.sh"; render_active_slot blue green'
        out_dark = subprocess.run([BASH, "-c", cmd_dark], capture_output=True, text=True, check=True).stdout
        self.assertIn("name: authnusers-blue@swarm", out_dark)
        self.assertIn("dark-authnusers-api:", out_dark)
        self.assertIn("Header(`X-LMS-Slot`, `green`)", out_dark)
        self.assertIn("service: authnusers-green@swarm", out_dark)
        self.assertIn("dark-authnusers-info:", out_dark)

        cmd_swapped = f'source "{BG_INFRA}/lib.sh"; render_active_slot green blue'
        out_swapped = subprocess.run([BASH, "-c", cmd_swapped], capture_output=True, text=True, check=True).stdout
        self.assertIn("name: authnusers-green@swarm", out_swapped)
        self.assertIn("Header(`X-LMS-Slot`, `blue`)", out_swapped)
        self.assertIn("service: authnusers-blue@swarm", out_swapped)

    def _deploy_on_fake_swarm(self, root: Path, name: str, env: dict[str, str]) -> tuple[int, dict[str, str], str]:
        """Runs the real `blue-green.sh deploy` with fake_swarm.sh as docker, curl and validation."""
        state, stubs = root / name, root / f"{name}-bin"
        state.mkdir()
        stubs.mkdir()
        initial = {
            "blue.replicas": "2", "blue.lms.slot.state": "live", "blue.lms.release": "v1",
            "green.replicas": "0", "green.lms.slot.state": "idle",
            "active-slot.yml": "          - name: authnusers-blue@swarm\n",
        }
        for file, content in initial.items():
            (state / file).write_text(content, encoding="utf-8")
        for tool in ("docker", "curl", "validation"):
            stub = stubs / tool
            stub.write_text(
                f'#!/usr/bin/env bash\nexec bash "{(BG_CAMPAIGN / "fake_swarm.sh").as_posix()}" {tool} "$@"\n',
                encoding="utf-8", newline="\n",
            )
            stub.chmod(0o755)
        script = (
            f'cd "{stubs.as_posix()}" && PATH="$PWD:$PATH" VALIDATION_CMD="$PWD/validation" '
            f'exec bash "{(BG_INFRA / "blue-green.sh").as_posix()}" deploy lms-authnusers:v2'
        )
        res = subprocess.run(
            [BASH, "-c", script],
            env={
                **os.environ, "FAKE_STATE": state.as_posix(), "BG_STACK": "lmsbg", "STANDBY_SECONDS": "0",
                "DRAIN_SECONDS": "0", "VERIFY_QUIET_SECONDS": "1", "POST_SWITCH_DELAY_SECONDS": "0",
                "READY_TIMEOUT": "2", **env,
            },
            capture_output=True, text=True, encoding="utf-8", check=False,
        )
        final = {
            f"{slot}.{field}": (state / f"{slot}.{field}").read_text(encoding="utf-8").strip()
            for slot in ("blue", "green") for field in ("replicas", "lms.slot.state")
        }
        final["public"] = re.search(r"name: authnusers-(\w+)@", (state / "active-slot.yml").read_text(encoding="utf-8"))[1]
        return res.returncode, final, res.stdout + res.stderr

    def test_deploy_exit_code_and_final_state_on_fake_swarm(self) -> None:
        blue_kept = {"public": "blue", "blue.replicas": "2", "blue.lms.slot.state": "live",
                     "green.replicas": "0", "green.lms.slot.state": "idle"}
        promoted = {"public": "green", "blue.replicas": "0", "blue.lms.slot.state": "idle",
                    "green.replicas": "2", "green.lms.slot.state": "live"}
        cases = {
            "success": ({}, 0, promoted),
            "keep-standby": ({"KEEP_STANDBY": "1"}, 0,
                             {**promoted, "blue.replicas": "2", "blue.lms.slot.state": "standby"}),
            "not-ready": ({"FAKE_NOT_READY": "green"}, 1, blue_kept),
            "dark-validation-failure": ({"FAKE_DARK_FAILS": "1"}, 1, blue_kept),
            "post-switch-rollback": ({"POST_SWITCH_INJECT_FAILURE": "functional-mismatch"}, 1, blue_kept),
            "setup-error": ({"CANDIDATE_ENV": "SPRING_PROFILES_ACTIVE=x"}, 2, blue_kept),
        }
        with tempfile.TemporaryDirectory() as tmp, ThreadPoolExecutor(len(cases)) as pool:
            runs = {name: pool.submit(self._deploy_on_fake_swarm, Path(tmp), name, env)
                    for name, (env, _, _) in cases.items()}
            for name, (_, expected_exit, expected_state) in cases.items():
                with self.subTest(scenario=name):
                    code, state, output = runs[name].result()
                    self.assertEqual(code, expected_exit, msg=output)
                    self.assertEqual(state, expected_state, msg=output)
                    self.assertNotIn("unbound variable", output)

    def test_run_blue_green_dry_run_all_scenarios(self) -> None:
        scenarios = {
            "success": ("expected_exit=0", "fault=none", "post_switch_inject=none"),
            "dark-validation-failure": (
                "expected_exit=1",
                "fault=SERVER_MAXHTTPREQUESTHEADERSIZE=768B",
                "post_switch_inject=none",
            ),
            "not-ready": (
                "expected_exit=1",
                "fault=SPRING_DATASOURCE_DRIVER_CLASS_NAME=invalid.Driver",
                "post_switch_inject=none",
            ),
            "post-switch-rollback": (
                "expected_exit=1",
                "fault=none",
                "post_switch_inject=functional-mismatch",
            ),
        }
        for scenario, expected_tokens in scenarios.items():
            with self.subTest(scenario=scenario):
                res = subprocess.run(
                    [
                        BASH,
                        str(BG_CAMPAIGN / "run-blue-green.sh"),
                        "--dry-run",
                        scenario,
                        "lms-authnusers:v2",
                        "2",
                    ],
                    capture_output=True,
                    text=True,
                    check=False,
                )
                self.assertEqual(res.returncode, 0, msg=res.stderr)
                for token in expected_tokens:
                    self.assertIn(token, res.stdout)
                self.assertIn("_r2", res.stdout)

    def test_run_blue_green_invalid_usage_exits_2(self) -> None:
        res = subprocess.run(
            [BASH, str(BG_CAMPAIGN / "run-blue-green.sh"), "unknown-scenario", "lms-authnusers:v2"],
            capture_output=True,
            text=True,
            check=False,
        )
        self.assertEqual(res.returncode, 2)

    def test_blue_green_validation_adapter_against_mock_server(self) -> None:
        state = val_tests._MockState()
        state.candidate_release = "0.0.1-v2"
        state.dark_slot = "green"
        server = val_tests.ThreadingHTTPServer(("127.0.0.1", 0), val_tests._build_handler(state))
        thread = val_tests.threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            base_url = f"http://127.0.0.1:{server.server_port}"
            with tempfile.TemporaryDirectory() as tmp:
                junit_path = Path(tmp) / "bg-dark.junit.xml"
                json_path = Path(tmp) / "bg-dark.json"
                env = {
                    **os.environ,
                    "TARGET_URL": base_url,
                    "SLOT_HEADER": "X-LMS-Slot: green",
                    "EXPECTED_RELEASE": "0.0.1-v2",
                    "PROBE_COUNT": "2",
                    "VALIDATION_RETRIES": "2",
                    "VALIDATION_RETRY_INTERVAL": "0.05",
                    "JUNIT_XML": str(junit_path),
                    "JSON_REPORT": str(json_path),
                }
                res = subprocess.run(
                    [BASH, str(CI_VAL / "blue-green-validation.sh")],
                    env=env,
                    capture_output=True,
                    text=True,
                    check=False,
                )
                self.assertEqual(res.returncode, 0, msg=res.stdout + res.stderr)
                self.assertTrue(junit_path.exists())
                self.assertTrue(json_path.exists())

                report = json.loads(json_path.read_text(encoding="utf-8"))
                names = {c["name"]: c["passed"] for c in report["checks"]}
                self.assertTrue(names["release_authnusers"])
                self.assertTrue(names["own_account_get_reader_200"])
                self.assertTrue(all(names.values()))
                # Every HTTP call carried X-LMS-Slot: green
                self.assertEqual({slot for _, _, slot in state.slot_headers}, {"green"})
                # Zero secrets leaked to reports
                raw_reports = junit_path.read_text(encoding="utf-8") + json_path.read_text(encoding="utf-8")
                self.assertNotIn("Mariaroberta!123", raw_reports)
                self.assertNotIn("Manuelino123!", raw_reports)
                self.assertNotIn(val_tests.LIB_TOKEN, raw_reports)

                # Wrong release must fail with exit 1
                bad_env = {**env, "EXPECTED_RELEASE": "0.0.1-wrong"}
                bad_res = subprocess.run(
                    [BASH, str(CI_VAL / "blue-green-validation.sh")],
                    env=bad_env,
                    capture_output=True,
                    text=True,
                    check=False,
                )
                self.assertEqual(bad_res.returncode, 1)
        finally:
            server.shutdown()
            server.server_close()

    def test_k6_runner_override_run_dir_and_fault_injected_marker(self) -> None:
        env = {
            **os.environ,
            "K6_RUNNER": "docker",
            "RUN_DIR_OVERRIDE": "/tmp/custom-bg-run",
        }
        res = subprocess.run(
            [
                BASH,
                str(BG_CAMPAIGN / "run-blue-green.sh"),
                "--dry-run",
                "post-switch-rollback",
                "lms-authnusers:v2",
                "1",
            ],
            env=env,
            capture_output=True,
            text=True,
            check=False,
        )
        self.assertEqual(res.returncode, 0, msg=res.stderr)
        self.assertIn("k6_mode=docker", res.stdout)
        self.assertIn("run_dir=/tmp/custom-bg-run", res.stdout)

        # Ensure blue-green.sh marks fault_injected before post-switch failure so summarize-run.py computes TTD/TTR
        bg_script = (BG_INFRA / "blue-green.sh").read_text(encoding="utf-8")
        self.assertIn("event fault_injected", bg_script)


if __name__ == "__main__":
    unittest.main()
