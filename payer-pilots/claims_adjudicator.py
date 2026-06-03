#!/usr/bin/env python3
"""
SNF Pre-Payment Claims Adjudicator  --  Two-MCP Fusion Demo
============================================================
Demonstrates how a Managed Care Organisation (MCO) adjudicates SNF claims
using **two** real data sources:

  MCP-1  Plan Internal Systems (demo)
         -> get_claim, get_member_eligibility, get_network_contract

  MCP-2  1Konnection Healthcare Intelligence
         -> facility_intelligence, medicaid_reimbursement,
            compliance_risk_profile, cross_reference_insights

BEFORE column = internal-only (what the plan has today).
AFTER  column = internal + 1Konnection (fused ground truth).

Run:  python claims_adjudicator.py
"""
from __future__ import annotations

import json
import textwrap
from dataclasses import dataclass, field
from datetime import date
from typing import Optional

# ---------------------------------------------------------------------------
# Hard-coded MCP responses (captured live from the two MCP servers)
# In production these would be real-time API calls.
# ---------------------------------------------------------------------------

# ---- MCP-1: Plan Internal Systems ----------------------------------------

CLAIMS = {
    "CLM-1001": {
        "claim_id": "CLM-1001",
        "member_id": "M-2001",
        "billing_ccn": "145026",
        "from_date": "2026-02-01",
        "to_date": "2026-02-23",
        "days": 22,
        "billed_amount": 4917.44,
        "revenue_code": "0022",
        "_source": "Plan Internal Systems",
    },
    "CLM-1002": {
        "claim_id": "CLM-1002",
        "member_id": "M-2002",
        "billing_ccn": "015019",
        "from_date": "2026-02-01",
        "to_date": "2026-03-03",
        "days": 30,
        "billed_amount": 15000.00,
        "revenue_code": "0022",
        "_source": "Plan Internal Systems",
    },
    "CLM-1003": {
        "claim_id": "CLM-1003",
        "member_id": "M-2003",
        "billing_ccn": "145026",
        "from_date": "2026-02-01",
        "to_date": "2026-02-21",
        "days": 20,
        "billed_amount": 4470.40,
        "revenue_code": "0022",
        "_source": "Plan Internal Systems",
    },
}

ELIGIBILITY = {
    "M-2001": {
        "eligible": True,
        "plan": "MA HMO Gold",
        "lob": "Medicare Advantage",
        "eff_from": "2025-01-01",
        "eff_to": "2026-12-31",
        "_source": "Plan Internal Systems",
    },
    "M-2002": {
        "eligible": True,
        "plan": "Medicaid MLTSS",
        "lob": "Medicaid MLTSS",
        "eff_from": "2025-07-01",
        "eff_to": "2026-12-31",
        "_source": "Plan Internal Systems",
    },
    "M-2003": {
        "eligible": False,
        "plan": "MA HMO Gold",
        "lob": "Medicare Advantage",
        "eff_from": "2024-01-01",
        "eff_to": "2025-09-30",
        "note": "coverage lapsed 2025-09-30",
        "_source": "Plan Internal Systems",
    },
}

CONTRACTS = {
    "145026": {
        "in_network": True,
        "contracted_per_diem": 223.52,
        "contract_id": "K-IL-118",
        "note": "contracted at 2025 rate -- not auto-updated when state repriced",
        "_source": "Plan Internal Systems",
    },
    "015019": {
        "in_network": True,
        "contracted_per_diem": 500.00,
        "contract_id": "K-AL-552",
        "_source": "Plan Internal Systems",
    },
}

# ---- MCP-2: 1Konnection Healthcare Intelligence --------------------------

FACILITY_INTEL = {
    "145026": {
        "name": "WESTMINSTER PLACE",
        "city": "EVANSTON",
        "state": "IL",
        "ownership_type": "Non profit - Corporation",
        "certified_beds": 105,
        "overall_5star": 5,
        "health_inspection": 5,
        "staffing": 5,
        "quality_measures": 5,
        "abuse_icon": "N",
        "_source": "1Konnection (CMS Provider Data Catalog)",
    },
    "015019": {
        "name": "MERRY WOOD LODGE",
        "city": "ELMORE",
        "state": "AL",
        "ownership_type": "For profit - Corporation",
        "certified_beds": None,
        "overall_5star": 1,
        "health_inspection": 1,
        "staffing": None,
        "quality_measures": None,
        "abuse_icon": "Y",
        "_source": "1Konnection (CMS Provider Data Catalog)",
    },
}

MEDICAID_RATES = {
    "IL": {
        "current_per_diem": 214.18,
        "prior_per_diem": 223.52,
        "effective": "2026-01-01",
        "yoy_change_dollars": -9.34,
        "yoy_change_pct": -4.18,
        "methodology": "IL HFS cost-based per-diem (Capital + Support + Nursing/Care)",
        "_source": "1Konnection (IL HFS Rate Notices)",
    },
}

COMPLIANCE_RISK = {
    "015019": {
        "risk_score": 100,
        "risk_band": "critical",
        "health_deficiencies": 17,
        "immediate_jeopardy": 5,
        "actual_harm_or_worse": 6,
        "fire_safety_deficiencies": 10,
        "penalties": 2,
        "total_fines": 182968.00,
        "abuse_flag": True,
        "top_tags": ["F600", "F607", "F610", "F835", "F812"],
        "_source": "1Konnection (CMS Deficiencies + Penalties)",
    },
}

CROSS_REF = {
    "015019": {
        "surfaced_insights": [
            {
                "signal": "resident_quality_safety_risk",
                "score": 95,
                "band": "critical",
                "evidence": [
                    "CMS abuse icon flagged (F600 domain)",
                    "Health inspection rating 1/5",
                    "Highest deficiency severity tier reached (weight 4/4)",
                ],
            },
            {
                "signal": "chain_operational_outlier",
                "score": 81,
                "band": "high",
                "evidence": [
                    "Facility overall 1/5 is 1.4 stars below chain average (2.4)",
                    "Chain 'GENESIS HEALTHCARE' spans 187 facilities",
                ],
            },
        ],
        "distress_detail": {
            "signal": "distress_turnaround_candidate",
            "score": 40,
            "evidence": [
                "5 immediate-jeopardy citations",
                "2 CMS penalties, $182,968 in fines",
            ],
        },
        "_source": "1Konnection (Cross-Reference Engine)",
    },
}


# ---------------------------------------------------------------------------
# Adjudication data classes
# ---------------------------------------------------------------------------


@dataclass
class AdjudicationResult:
    claim_id: str
    decision: str  # PAY, PEND, DENY
    allowed_amount: float
    per_diem_used: float
    days: int
    dollars_caught: float
    reason: str
    sources: list[str] = field(default_factory=list)
    integrity_flags: list[str] = field(default_factory=list)


# ---------------------------------------------------------------------------
# Internal-only adjudication (BEFORE -- what the plan has today)
# ---------------------------------------------------------------------------


def adjudicate_internal_only(claim_id: str) -> AdjudicationResult:
    """Adjudicate using ONLY Plan Internal Systems (MCP-1)."""
    claim = CLAIMS[claim_id]
    elig = ELIGIBILITY[claim["member_id"]]
    contract = CONTRACTS[claim["billing_ccn"]]

    sources = [
        "Plan Internal Systems -> get_claim",
        "Plan Internal Systems -> get_member_eligibility",
        "Plan Internal Systems -> get_network_contract",
    ]

    # Step 1: eligibility check
    if not elig["eligible"]:
        return AdjudicationResult(
            claim_id=claim_id,
            decision="DENY",
            allowed_amount=0.0,
            per_diem_used=0.0,
            days=claim["days"],
            dollars_caught=claim["billed_amount"],
            reason=f"Member {claim['member_id']} not eligible "
            f"({elig.get('note', 'coverage inactive')})",
            sources=sources,
        )

    # Step 2: network check
    if not contract["in_network"]:
        return AdjudicationResult(
            claim_id=claim_id,
            decision="DENY",
            allowed_amount=0.0,
            per_diem_used=0.0,
            days=claim["days"],
            dollars_caught=claim["billed_amount"],
            reason=f"CCN {claim['billing_ccn']} out-of-network",
            sources=sources,
        )

    # Step 3: price from contract
    per_diem = contract["contracted_per_diem"]
    allowed = round(per_diem * claim["days"], 2)

    return AdjudicationResult(
        claim_id=claim_id,
        decision="PAY",
        allowed_amount=allowed,
        per_diem_used=per_diem,
        days=claim["days"],
        dollars_caught=round(claim["billed_amount"] - allowed, 2)
        if claim["billed_amount"] > allowed
        else 0.0,
        reason=f"Eligible + in-network; pay at contracted ${per_diem}/day",
        sources=sources,
    )


# ---------------------------------------------------------------------------
# Fused adjudication (AFTER -- internal + 1Konnection)
# ---------------------------------------------------------------------------


def adjudicate_fused(claim_id: str) -> AdjudicationResult:
    """Adjudicate using Plan Internal Systems + 1Konnection (both MCPs)."""
    claim = CLAIMS[claim_id]
    elig = ELIGIBILITY[claim["member_id"]]
    contract = CONTRACTS[claim["billing_ccn"]]
    ccn = claim["billing_ccn"]

    sources = [
        "Plan Internal Systems -> get_claim",
        "Plan Internal Systems -> get_member_eligibility",
        "Plan Internal Systems -> get_network_contract",
    ]

    # Step 1: eligibility (same as internal)
    if not elig["eligible"]:
        return AdjudicationResult(
            claim_id=claim_id,
            decision="DENY",
            allowed_amount=0.0,
            per_diem_used=0.0,
            days=claim["days"],
            dollars_caught=claim["billed_amount"],
            reason=f"Member {claim['member_id']} not eligible "
            f"({elig.get('note', 'coverage inactive')})",
            sources=sources,
        )

    integrity_flags: list[str] = []

    # Step 2: 1Konnection facility intelligence
    fac = FACILITY_INTEL.get(ccn)
    if fac:
        sources.append("1Konnection -> facility_intelligence")

    # Step 3: 1Konnection compliance risk profile
    risk = COMPLIANCE_RISK.get(ccn)
    if risk:
        sources.append("1Konnection -> compliance_risk_profile")
        if risk["abuse_flag"]:
            integrity_flags.append(
                f"ABUSE FLAG: CMS abuse icon active "
                f"(risk score {risk['risk_score']}/{risk['risk_band']})"
            )
        if risk["immediate_jeopardy"] > 0:
            integrity_flags.append(
                f"IMMEDIATE JEOPARDY: {risk['immediate_jeopardy']} IJ citations"
            )
        if risk["total_fines"] > 0:
            integrity_flags.append(
                f"CMS FINES: ${risk['total_fines']:,.0f} "
                f"across {risk['penalties']} penalties"
            )

    # Step 4: 1Konnection cross-reference insights
    xref = CROSS_REF.get(ccn)
    if xref:
        sources.append("1Konnection -> cross_reference_insights")
        for insight in xref["surfaced_insights"]:
            if insight["score"] >= 70:
                integrity_flags.append(
                    f"INSIGHT [{insight['band'].upper()}]: "
                    f"{insight['signal']} (score {insight['score']})"
                )

    # If integrity flags exist -> PEND for review
    if integrity_flags:
        contract_allowed = round(
            contract["contracted_per_diem"] * claim["days"], 2
        )
        return AdjudicationResult(
            claim_id=claim_id,
            decision="PEND",
            allowed_amount=0.0,
            per_diem_used=0.0,
            days=claim["days"],
            dollars_caught=contract_allowed,
            reason="Payment-integrity hold: provider flagged by 1Konnection",
            sources=sources,
            integrity_flags=integrity_flags,
        )

    # Step 5: 1Konnection Medicaid rate (use current rate if available)
    state = fac["state"] if fac else None
    rate_info = MEDICAID_RATES.get(state) if state else None

    if rate_info:
        sources.append("1Konnection -> medicaid_reimbursement")
        current_rate = rate_info["current_per_diem"]
        contract_rate = contract["contracted_per_diem"]

        if contract_rate > current_rate:
            # Stale contract rate -- reprice to current
            per_diem = current_rate
            allowed = round(per_diem * claim["days"], 2)
            stale_allowed = round(contract_rate * claim["days"], 2)
            overpayment = round(stale_allowed - allowed, 2)
            return AdjudicationResult(
                claim_id=claim_id,
                decision="PAY",
                allowed_amount=allowed,
                per_diem_used=per_diem,
                days=claim["days"],
                dollars_caught=overpayment,
                reason=(
                    f"Eligible + in-network; repriced from stale contract "
                    f"${contract_rate}/day to current IL Medicaid "
                    f"${current_rate}/day (YoY {rate_info['yoy_change_pct']:+.2f}%)"
                ),
                sources=sources,
            )
        else:
            per_diem = contract_rate
            allowed = round(per_diem * claim["days"], 2)
            return AdjudicationResult(
                claim_id=claim_id,
                decision="PAY",
                allowed_amount=allowed,
                per_diem_used=per_diem,
                days=claim["days"],
                dollars_caught=0.0,
                reason=f"Eligible + in-network + clean; pay at ${per_diem}/day",
                sources=sources,
            )
    else:
        # No rate override available -- use contract
        per_diem = contract["contracted_per_diem"]
        allowed = round(per_diem * claim["days"], 2)
        return AdjudicationResult(
            claim_id=claim_id,
            decision="PAY",
            allowed_amount=allowed,
            per_diem_used=per_diem,
            days=claim["days"],
            dollars_caught=0.0,
            reason=f"Eligible + in-network + clean; pay at contract ${per_diem}/day",
            sources=sources,
        )


# ---------------------------------------------------------------------------
# Output formatting
# ---------------------------------------------------------------------------

SEPARATOR = "=" * 88


def fmt_result(label: str, r: AdjudicationResult) -> str:
    lines = [
        f"  [{label}]",
        f"    Decision        : {r.decision}",
        f"    Allowed amount  : ${r.allowed_amount:,.2f}"
        if r.allowed_amount
        else f"    Allowed amount  : $0.00",
        f"    Per-diem used   : ${r.per_diem_used}/day"
        if r.per_diem_used
        else "    Per-diem used   : n/a",
        f"    Days            : {r.days}",
        f"    Dollars caught  : ${r.dollars_caught:,.2f}",
        f"    Reason          : {r.reason}",
    ]
    if r.integrity_flags:
        lines.append("    Integrity flags :")
        for flag in r.integrity_flags:
            lines.append(f"      - {flag}")
    lines.append("    Sources         :")
    for src in r.sources:
        lines.append(f"      - {src}")
    return "\n".join(lines)


def run_adjudication() -> str:
    """Run all three claims, return formatted output."""
    output_lines: list[str] = []
    claim_ids = ["CLM-1001", "CLM-1002", "CLM-1003"]
    total_internal_caught = 0.0
    total_fused_caught = 0.0

    output_lines.append(SEPARATOR)
    output_lines.append(
        "  SNF Pre-Payment Claims Adjudicator  --  Two-MCP Fusion"
    )
    output_lines.append(
        "  MCP-1: Plan Internal Systems (demo)  |  MCP-2: 1Konnection Healthcare Intelligence"
    )
    output_lines.append(SEPARATOR)

    for cid in claim_ids:
        claim = CLAIMS[cid]
        output_lines.append("")
        output_lines.append(f"CLAIM {cid}")
        output_lines.append(f"  Member: {claim['member_id']}  |  "
                            f"CCN: {claim['billing_ccn']}  |  "
                            f"Days: {claim['days']}  |  "
                            f"Billed: ${claim['billed_amount']:,.2f}")
        output_lines.append("-" * 88)

        internal = adjudicate_internal_only(cid)
        fused = adjudicate_fused(cid)

        total_internal_caught += internal.dollars_caught
        total_fused_caught += fused.dollars_caught

        output_lines.append(fmt_result("BEFORE  (Internal-only)", internal))
        output_lines.append("")
        output_lines.append(fmt_result("AFTER   (Internal + 1Konnection)", fused))
        output_lines.append("")

    # Summary table
    output_lines.append(SEPARATOR)
    output_lines.append("  SUMMARY: BEFORE vs AFTER")
    output_lines.append(SEPARATOR)
    header = f"  {'Claim':<12} {'BEFORE Decision':<18} {'BEFORE Allowed':>16} {'AFTER Decision':<18} {'AFTER Allowed':>16} {'$ Caught by Fusion':>20}"
    output_lines.append(header)
    output_lines.append("  " + "-" * 102)

    for cid in claim_ids:
        internal = adjudicate_internal_only(cid)
        fused = adjudicate_fused(cid)
        delta = fused.dollars_caught - internal.dollars_caught
        if delta < 0:
            delta = 0.0
        before_allowed = f"${internal.allowed_amount:,.2f}" if internal.allowed_amount else "$0.00"
        after_allowed = f"${fused.allowed_amount:,.2f}" if fused.allowed_amount else "$0.00"
        output_lines.append(
            f"  {cid:<12} {internal.decision:<18} {before_allowed:>16} "
            f"{fused.decision:<18} {after_allowed:>16} {f'${delta:,.2f}':>20}"
        )

    output_lines.append("  " + "-" * 102)

    # The key punchline
    output_lines.append("")
    output_lines.append(
        "  KEY INSIGHT: The claim internal systems AUTO-PAY ($15,000.00) is the one"
    )
    output_lines.append(
        "  1Konnection FLAGS (abuse, $182,968 fines, 5 IJ) -- you need BOTH MCPs."
    )
    output_lines.append("")
    output_lines.append(SEPARATOR)

    return "\n".join(output_lines)


# ---------------------------------------------------------------------------
# main
# ---------------------------------------------------------------------------

if __name__ == "__main__":
    print(run_adjudication())
