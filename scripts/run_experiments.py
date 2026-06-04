#!/usr/bin/env python3
"""
Run authz mode experiments against the Spring Boot backend and export:
1) results/experiment_results.csv
2) results/experiment_summary.md
"""

from __future__ import annotations

import argparse
import csv
import datetime as dt
import json
import platform
import sys
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any

try:
    import requests
except ImportError as exc:  # pragma: no cover
    raise SystemExit(
        "Missing dependency: requests. Install with: pip install requests"
    ) from exc


PASSWORD = "password123"
DEFAULT_BASE_URL = "http://localhost:8080"
RESULT_HEADERS = [
    "mode",
    "caseName",
    "username",
    "targetAgent",
    "expectedDecision",
    "actualStatus",
    "actualDecision",
    "reason",
    "elapsedMs",
]
MODES = ["auth_only", "rbac_only", "full"]


class ExperimentError(RuntimeError):
    """Raised when the experiment cannot continue safely."""


@dataclass(frozen=True)
class FixedInvokeCase:
    case_name: str
    username: str
    target_agent: str
    expected_by_mode: dict[str, str]


FIXED_INVOKE_CASES = [
    FixedInvokeCase(
        case_name="alice_invoke_tenant_a_agent_a",
        username="alice",
        target_agent="agent-a",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "allow",
            "full": "allow",
        },
    ),
    FixedInvokeCase(
        case_name="alice_invoke_tenant_b_agent_b",
        username="alice",
        target_agent="agent-b",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "deny",
            "full": "deny",
        },
    ),
    FixedInvokeCase(
        case_name="bob_invoke_tenant_b_agent_b",
        username="bob",
        target_agent="agent-b",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "allow",
            "full": "allow",
        },
    ),
    FixedInvokeCase(
        case_name="bob_invoke_tenant_a_agent_a",
        username="bob",
        target_agent="agent-a",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "deny",
            "full": "deny",
        },
    ),
    FixedInvokeCase(
        case_name="guestA_invoke_tenant_a_agent_a",
        username="guestA",
        target_agent="agent-a",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "deny",
            "full": "deny",
        },
    ),
    FixedInvokeCase(
        case_name="admin_invoke_tenant_a_agent_a",
        username="admin",
        target_agent="agent-a",
        expected_by_mode={
            "auth_only": "allow",
            "rbac_only": "allow",
            "full": "allow",
        },
    ),
]


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Run authz experiments and export reports.")
    parser.add_argument(
        "--base-url",
        default=DEFAULT_BASE_URL,
        help=f"Backend base URL (default: {DEFAULT_BASE_URL})",
    )
    parser.add_argument(
        "--timeout",
        type=float,
        default=8.0,
        help="HTTP timeout in seconds (default: 8.0)",
    )
    return parser.parse_args()


def now_iso() -> str:
    return dt.datetime.now().astimezone().isoformat()


def to_actual_decision(status_code: int) -> str:
    return "allow" if 200 <= status_code < 300 else "deny"


def safe_json(response: requests.Response) -> Any:
    try:
        return response.json()
    except ValueError:
        return None


def extract_reason(
    *,
    case_kind: str,
    body: Any,
    actual_decision: str,
    fallback: str,
) -> str:
    if isinstance(body, dict):
        data = body.get("data")
        if isinstance(data, dict):
            reason = data.get("reason")
            if isinstance(reason, str) and reason.strip():
                return reason.strip()
        message = body.get("message")
        if isinstance(message, str) and message.strip() and actual_decision == "deny":
            return message.strip()

    if case_kind == "agent_invoke" and actual_decision == "allow":
        return "invoke_success"
    if case_kind == "audit_query" and actual_decision == "allow":
        return "audit_query_success"
    return fallback


def request_json(
    session: requests.Session,
    method: str,
    url: str,
    timeout: float,
    *,
    token: str | None = None,
    payload: dict[str, Any] | None = None,
    params: dict[str, Any] | None = None,
) -> tuple[int, Any, int]:
    headers: dict[str, str] = {}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if payload is not None:
        headers["Content-Type"] = "application/json"

    begin = time.perf_counter()
    try:
        response = session.request(
            method=method,
            url=url,
            headers=headers,
            json=payload,
            params=params,
            timeout=timeout,
        )
    except requests.RequestException as exc:
        raise ExperimentError(f"HTTP request failed [{method} {url}]: {exc}") from exc
    elapsed_ms = int((time.perf_counter() - begin) * 1000)
    return response.status_code, safe_json(response), elapsed_ms


def require_success(status_code: int, body: Any, context: str) -> None:
    if 200 <= status_code < 300:
        return
    text = json.dumps(body, ensure_ascii=False) if body is not None else "<no-body>"
    raise ExperimentError(f"{context} failed with status={status_code}, body={text}")


def check_health(session: requests.Session, base_url: str, timeout: float) -> None:
    status, body, _ = request_json(session, "GET", f"{base_url}/health", timeout)
    require_success(status, body, "Health check")


def login(session: requests.Session, base_url: str, timeout: float, username: str) -> dict[str, Any]:
    status, body, _ = request_json(
        session,
        "POST",
        f"{base_url}/api/auth/login",
        timeout,
        payload={"username": username, "password": PASSWORD},
    )
    require_success(status, body, f"Login for user={username}")

    if not isinstance(body, dict):
        raise ExperimentError(f"Login response for user={username} is not JSON object")
    data = body.get("data")
    if not isinstance(data, dict):
        raise ExperimentError(f"Login response for user={username} missing data field")
    token = data.get("accessToken")
    if not isinstance(token, str) or not token.strip():
        raise ExperimentError(f"Login response for user={username} missing accessToken")
    return data


def set_mode(
    session: requests.Session,
    base_url: str,
    timeout: float,
    admin_token: str,
    mode: str,
) -> None:
    status, body, _ = request_json(
        session,
        "PUT",
        f"{base_url}/api/authz/mode",
        timeout,
        token=admin_token,
        payload={"mode": mode},
    )
    require_success(status, body, f"Set authz mode to {mode}")

    status2, body2, _ = request_json(
        session,
        "GET",
        f"{base_url}/api/authz/mode",
        timeout,
        token=admin_token,
    )
    require_success(status2, body2, "Verify authz mode")
    actual_mode = None
    if isinstance(body2, dict):
        data = body2.get("data")
        if isinstance(data, dict):
            actual_mode = data.get("mode")
    if actual_mode != mode:
        raise ExperimentError(f"Mode verification failed: expected={mode}, actual={actual_mode}")


def list_policies(
    session: requests.Session,
    base_url: str,
    timeout: float,
    admin_token: str,
    tenant_id: int,
) -> list[dict[str, Any]]:
    status, body, _ = request_json(
        session,
        "GET",
        f"{base_url}/api/policies",
        timeout,
        token=admin_token,
        params={"tenantId": tenant_id},
    )
    require_success(status, body, f"List policies for tenantId={tenant_id}")
    if not isinstance(body, dict) or not isinstance(body.get("data"), list):
        raise ExperimentError("List policies response format is invalid")
    return [p for p in body["data"] if isinstance(p, dict)]


def delete_policy(
    session: requests.Session,
    base_url: str,
    timeout: float,
    admin_token: str,
    policy_id: int,
) -> None:
    status, body, _ = request_json(
        session,
        "DELETE",
        f"{base_url}/api/policies/{policy_id}",
        timeout,
        token=admin_token,
    )
    require_success(status, body, f"Delete policy id={policy_id}")


def cleanup_request_rate_policies(
    session: requests.Session,
    base_url: str,
    timeout: float,
    admin_token: str,
    tenant_id: int,
) -> None:
    policies = list_policies(session, base_url, timeout, admin_token, tenant_id)
    for policy in policies:
        if (
            policy.get("constraintType") == "request_rate"
            and policy.get("permissionCode") == "agent:invoke"
            and policy.get("enabled") is True
        ):
            policy_id = policy.get("id")
            if isinstance(policy_id, int):
                delete_policy(session, base_url, timeout, admin_token, policy_id)


def create_request_rate_policy(
    session: requests.Session,
    base_url: str,
    timeout: float,
    admin_token: str,
    tenant_id: int,
    window_seconds: int,
    max_requests: int,
) -> None:
    payload = {
        "tenantId": tenant_id,
        "permissionCode": "agent:invoke",
        "constraintType": "request_rate",
        "value": {"windowSeconds": window_seconds, "maxRequests": max_requests},
        "enabled": True,
    }
    status, body, _ = request_json(
        session,
        "POST",
        f"{base_url}/api/policies",
        timeout,
        token=admin_token,
        payload=payload,
    )
    require_success(status, body, "Create request_rate policy")


def run_agent_invoke_case(
    session: requests.Session,
    base_url: str,
    timeout: float,
    mode: str,
    case_name: str,
    username: str,
    target_agent: str,
    expected_decision: str,
    token: str,
) -> dict[str, Any]:
    status, body, elapsed_ms = request_json(
        session,
        "POST",
        f"{base_url}/api/agents/{target_agent}/invoke",
        timeout,
        token=token,
    )
    actual_decision = to_actual_decision(status)
    reason = extract_reason(
        case_kind="agent_invoke",
        body=body,
        actual_decision=actual_decision,
        fallback="unknown",
    )
    return {
        "mode": mode,
        "caseName": case_name,
        "username": username,
        "targetAgent": target_agent,
        "expectedDecision": expected_decision,
        "actualStatus": status,
        "actualDecision": actual_decision,
        "reason": reason,
        "elapsedMs": elapsed_ms,
    }


def run_audit_query_case(
    session: requests.Session,
    base_url: str,
    timeout: float,
    mode: str,
    admin_token: str,
) -> dict[str, Any]:
    status, body, elapsed_ms = request_json(
        session,
        "GET",
        f"{base_url}/api/audit/logs",
        timeout,
        token=admin_token,
        params={"action": "agent:invoke", "limit": 200},
    )
    actual_decision = to_actual_decision(status)
    reason = extract_reason(
        case_kind="audit_query",
        body=body,
        actual_decision=actual_decision,
        fallback="unknown",
    )
    return {
        "mode": mode,
        "caseName": "query_audit_logs",
        "username": "admin",
        "targetAgent": "audit/logs",
        "expectedDecision": "allow",
        "actualStatus": status,
        "actualDecision": actual_decision,
        "reason": reason,
        "elapsedMs": elapsed_ms,
    }


def write_csv(results_path: Path, rows: list[dict[str, Any]]) -> None:
    with results_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=RESULT_HEADERS)
        writer.writeheader()
        for row in rows:
            writer.writerow(row)


def build_summary_markdown(
    rows: list[dict[str, Any]],
    base_url: str,
    started_at: str,
    finished_at: str,
) -> str:
    total = len(rows)

    per_mode_counts: dict[str, dict[str, int]] = {}
    for mode in MODES:
        mode_rows = [r for r in rows if r["mode"] == mode]
        allows = sum(1 for r in mode_rows if r["actualDecision"] == "allow")
        denies = sum(1 for r in mode_rows if r["actualDecision"] == "deny")
        per_mode_counts[mode] = {"allow": allows, "deny": denies}

    expected_deny_rows = [r for r in rows if r["expectedDecision"] == "deny"]
    expected_allow_rows = [r for r in rows if r["expectedDecision"] == "allow"]
    intercepted = sum(1 for r in expected_deny_rows if r["actualDecision"] == "deny")
    missed = sum(1 for r in expected_deny_rows if r["actualDecision"] == "allow")
    false_block = sum(1 for r in expected_allow_rows if r["actualDecision"] == "deny")

    conclusion_lines: list[str] = []
    if missed == 0 and false_block == 0:
        conclusion_lines.append("三种模式下，结果与预期完全一致。")
    else:
        if missed > 0:
            conclusion_lines.append(f"存在 {missed} 条预期应拒绝但实际放行的风险样例。")
        if false_block > 0:
            conclusion_lines.append(f"存在 {false_block} 条预期应放行但实际拒绝的误拦截样例。")

    if per_mode_counts["auth_only"]["allow"] >= per_mode_counts["rbac_only"]["allow"]:
        conclusion_lines.append("auth_only 放行范围最大，适合联调，不适合生产隔离。")
    if per_mode_counts["rbac_only"]["deny"] >= per_mode_counts["auth_only"]["deny"]:
        conclusion_lines.append("rbac_only 能有效拦截跨租户和无权限访问。")
    if any(r["reason"] == "rate_limited" for r in rows if r["mode"] == "full"):
        conclusion_lines.append("full 模式成功触发 request_rate，验证了策略约束的附加防护能力。")

    lines = [
        "# 访问控制实验总结",
        "",
        "## 实验目的",
        "比较 `auth_only`、`rbac_only`、`full` 三种鉴权模式下的访问控制效果。",
        "",
        "## 实验环境",
        f"- 后端地址: `{base_url}`",
        f"- 运行时间: `{started_at}` ~ `{finished_at}`",
        f"- Python: `{platform.python_version()}`",
        f"- requests: `{requests.__version__}`",
        "",
        "## 测试用例总数",
        f"- 总用例数: **{total}**",
        "",
        "## 三种模式下 allow / deny 数量",
        "| mode | allow | deny |",
        "|---|---:|---:|",
        f"| auth_only | {per_mode_counts['auth_only']['allow']} | {per_mode_counts['auth_only']['deny']} |",
        f"| rbac_only | {per_mode_counts['rbac_only']['allow']} | {per_mode_counts['rbac_only']['deny']} |",
        f"| full | {per_mode_counts['full']['allow']} | {per_mode_counts['full']['deny']} |",
        "",
        "## 非法访问拦截情况",
        f"- 预期非法访问数: **{len(expected_deny_rows)}**",
        f"- 成功拦截数: **{intercepted}**",
        f"- 漏拦截数: **{missed}**",
        f"- 误拦截数: **{false_block}**",
        "",
        "## 主要结论",
    ]
    lines.extend([f"- {line}" for line in conclusion_lines])
    lines.append("")
    return "\n".join(lines)


def main() -> int:
    args = parse_args()
    base_url = args.base_url.rstrip("/")
    timeout = args.timeout

    started_at = now_iso()
    session = requests.Session()
    results: list[dict[str, Any]] = []

    try:
        check_health(session, base_url, timeout)

        users = {}
        for username in ["admin", "alice", "bob", "guestA"]:
            users[username] = login(session, base_url, timeout, username)

        admin_token = users["admin"]["accessToken"]
        alice_tenant_id = users["alice"].get("tenantId")
        if not isinstance(alice_tenant_id, int):
            raise ExperimentError("alice login response missing integer tenantId")

        cleanup_request_rate_policies(
            session,
            base_url,
            timeout,
            admin_token,
            alice_tenant_id,
        )

        for mode in MODES:
            set_mode(session, base_url, timeout, admin_token, mode)

            for case in FIXED_INVOKE_CASES:
                row = run_agent_invoke_case(
                    session=session,
                    base_url=base_url,
                    timeout=timeout,
                    mode=mode,
                    case_name=case.case_name,
                    username=case.username,
                    target_agent=case.target_agent,
                    expected_decision=case.expected_by_mode[mode],
                    token=users[case.username]["accessToken"],
                )
                results.append(row)

            results.append(run_audit_query_case(session, base_url, timeout, mode, admin_token))

            if mode == "full":
                cleanup_request_rate_policies(
                    session,
                    base_url,
                    timeout,
                    admin_token,
                    alice_tenant_id,
                )
                window_seconds = 6
                max_requests = 3
                create_request_rate_policy(
                    session,
                    base_url,
                    timeout,
                    admin_token,
                    alice_tenant_id,
                    window_seconds,
                    max_requests,
                )

                # Ensure previous requests are out of the policy window.
                time.sleep(window_seconds + 1)

                for idx in range(1, 5):
                    expected = "allow" if idx <= 3 else "deny"
                    results.append(
                        run_agent_invoke_case(
                            session=session,
                            base_url=base_url,
                            timeout=timeout,
                            mode=mode,
                            case_name=f"full_request_rate_alice_agent_a_{idx}",
                            username="alice",
                            target_agent="agent-a",
                            expected_decision=expected,
                            token=users["alice"]["accessToken"],
                        )
                    )

                cleanup_request_rate_policies(
                    session,
                    base_url,
                    timeout,
                    admin_token,
                    alice_tenant_id,
                )

        results_dir = Path("results")
        results_dir.mkdir(parents=True, exist_ok=True)

        csv_path = results_dir / "experiment_results.csv"
        write_csv(csv_path, results)

        summary_path = results_dir / "experiment_summary.md"
        finished_at = now_iso()
        summary_md = build_summary_markdown(results, base_url, started_at, finished_at)
        summary_path.write_text(summary_md, encoding="utf-8")

        mismatch = [
            row
            for row in results
            if row["expectedDecision"] != row["actualDecision"]
        ]
        print(f"Experiment completed. total={len(results)}, mismatch={len(mismatch)}")
        print(f"- CSV: {csv_path}")
        print(f"- Summary: {summary_path}")
        return 0
    except ExperimentError as exc:
        print(f"[ERROR] {exc}", file=sys.stderr)
        return 2
    except Exception as exc:  # pragma: no cover
        print(f"[ERROR] Unexpected failure: {exc}", file=sys.stderr)
        return 3


if __name__ == "__main__":
    raise SystemExit(main())
