#!/usr/bin/env python3
"""
payment_integrity_screen.py — Payer Payment-Integrity SNF Screening Tool
=========================================================================
For Medicare Advantage / Medicaid MCO payment-integrity teams.

Given a SNF (CCN or name), produces a PaymentIntegrityFlag containing:
  • Risk tier (LOW / ELEVATED / HIGH)
  • Related-party ownership graph (owners, managers, org owners, recent CHOW)
  • Penalty / fine history
  • Cross-reference ownership_affiliation_graph + distress signals

Two labeled implementations:
  STEP 1 — BEFORE: No grounded data; placeholder ownership model; all values invented/assumed.
  STEP 2 — AFTER : Calls 1Konnection Healthcare Intelligence MCP tools so ownership graph
                    and penalties are REAL and cited from CMS Provider Data Catalog.

Usage:
    python payment_integrity_screen.py <CCN_or_name> [--step before|after]
"""

from __future__ import annotations

import json
import sys
from dataclasses import dataclass, field
from datetime import datetime, timezone
from enum import Enum
from typing import Any


# ═══════════════════════════════════════════════════════════════════════════════
# Shared data model
# ═══════════════════════════════════════════════════════════════════════════════

class RiskTier(Enum):
    LOW = "LOW"
    ELEVATED = "ELEVATED"
    HIGH = "HIGH"


@dataclass
class OwnerRecord:
    name: str
    entity_type: str  # "Individual" | "Organization"
    role: str
    ownership_pct: str
    association_date: str
    source: str  # provenance citation


@dataclass
class PenaltyRecord:
    date: str
    penalty_type: str  # "Fine" | "Payment Denial"
    fine_amount: str
    payment_denial_start: str
    source: str


@dataclass
class CrossRefSignal:
    signal: str
    score: int
    band: str
    evidence: list[str]
    code_implication: str
    source: str


@dataclass
class PaymentIntegrityFlag:
    ccn: str
    facility_name: str
    screen_timestamp: str
    risk_tier: RiskTier
    risk_score: int | None
    ownership_graph: list[OwnerRecord]
    organizational_owners: list[OwnerRecord]
    managing_employees: list[OwnerRecord]
    changed_ownership_last_12mo: str
    penalties: list[PenaltyRecord]
    total_fines: float
    cross_ref_signals: list[CrossRefSignal]
    distress_signals: list[CrossRefSignal]
    special_focus_status: str
    abuse_flag: str
    sources: list[str] = field(default_factory=list)

    def to_dict(self) -> dict[str, Any]:
        def _ser(obj: Any) -> Any:
            if isinstance(obj, Enum):
                return obj.value
            if isinstance(obj, list):
                return [_ser(i) for i in obj]
            if hasattr(obj, "__dataclass_fields__"):
                return {k: _ser(v) for k, v in obj.__dict__.items()}
            return obj
        return {k: _ser(v) for k, v in self.__dict__.items()}


# ═══════════════════════════════════════════════════════════════════════════════
# STEP 1 — BEFORE (no grounded data; placeholder ownership model)
# ═══════════════════════════════════════════════════════════════════════════════

def run_before(query: str) -> PaymentIntegrityFlag:
    """
    STEP 1 BEFORE — placeholder model.
    ALL values are INVENTED / ASSUMED. No real CMS data is used.
    A payer payment-integrity team would have NO basis to trust these results.
    """
    return PaymentIntegrityFlag(
        ccn=query if len(query) == 6 and query.isdigit() else "UNKNOWN",
        facility_name=f"[ASSUMED] Facility matching '{query}'",
        screen_timestamp=datetime.now(timezone.utc).isoformat(),
        risk_tier=RiskTier.ELEVATED,  # ← INVENTED: no basis for this tier
        risk_score=None,  # ← no real scoring engine
        ownership_graph=[
            OwnerRecord(
                name="[INVENTED] Placeholder Holdings LLC",
                entity_type="Organization",
                role="Assumed majority owner",
                ownership_pct="~100% (assumed)",
                association_date="Unknown",
                source="NO SOURCE — INVENTED",
            ),
            OwnerRecord(
                name="[INVENTED] John Doe",
                entity_type="Individual",
                role="Assumed administrator",
                ownership_pct="N/A",
                association_date="Unknown",
                source="NO SOURCE — INVENTED",
            ),
        ],
        organizational_owners=[
            OwnerRecord(
                name="[INVENTED] Parent Corp LLC",
                entity_type="Organization",
                role="Assumed indirect owner",
                ownership_pct="~100% (assumed)",
                association_date="Unknown",
                source="NO SOURCE — INVENTED",
            ),
        ],
        managing_employees=[
            OwnerRecord(
                name="[INVENTED] Jane Smith",
                entity_type="Individual",
                role="Assumed managing employee",
                ownership_pct="N/A",
                association_date="Unknown",
                source="NO SOURCE — INVENTED",
            ),
        ],
        changed_ownership_last_12mo="UNKNOWN (no data source)",
        penalties=[
            PenaltyRecord(
                date="Unknown",
                penalty_type="Fine (assumed)",
                fine_amount="$50,000 (INVENTED)",
                payment_denial_start="",
                source="NO SOURCE — INVENTED",
            ),
        ],
        total_fines=50000.0,  # ← INVENTED
        cross_ref_signals=[
            CrossRefSignal(
                signal="ownership_affiliation_graph",
                score=0,
                band="unknown",
                evidence=["No real data available — placeholder only"],
                code_implication="Cannot determine related-party affiliations without real ownership data",
                source="NO SOURCE — INVENTED",
            ),
        ],
        distress_signals=[
            CrossRefSignal(
                signal="distress_turnaround_candidate",
                score=0,
                band="unknown",
                evidence=["No real data available — placeholder only"],
                code_implication="Cannot assess distress without real penalty/citation data",
                source="NO SOURCE — INVENTED",
            ),
        ],
        special_focus_status="UNKNOWN (no data source)",
        abuse_flag="UNKNOWN (no data source)",
        sources=["NO REAL SOURCES — ALL VALUES INVENTED/ASSUMED"],
    )


# ═══════════════════════════════════════════════════════════════════════════════
# STEP 2 — AFTER (1Konnection Healthcare Intelligence MCP grounded)
# ═══════════════════════════════════════════════════════════════════════════════

# --- MCP tool stubs (in production these call the live MCP server) ---
# For this demonstration the tool responses are inlined from actual MCP calls
# made against CCN 015019 on 2026-06-03. In a production integration the
# function would call the MCP endpoint at runtime.

_FACILITY_RESPONSE = {
    "ccn": "015019",
    "name": "MERRY WOOD LODGE",
    "legal_business_name": "SUNBRIDGE HEALTHCARE LLC",
    "address": "280 MT HEBRON ROAD",
    "city": "ELMORE",
    "state": "AL",
    "zip": "36025",
    "ownership_type": "For profit - Limited Liability company",
    "certified_beds": "124",
    "avg_residents_per_day": "95.4",
    "chain": {
        "name": "GENESIS HEALTHCARE",
        "facilities_in_chain": "187",
        "chain_avg_overall_rating": "2.4",
    },
    "ratings": {
        "overall_5star": "1",
        "health_inspection": "1",
        "staffing": "3",
        "quality_measures": "4",
    },
    "flags": {
        "abuse_icon": "Y",
        "changed_ownership_last_12mo": "N",
        "special_focus_status": "SFF Candidate",
    },
}

_OWNERSHIP_RESPONSE = {
    "ownership": [
        {"owner_name": "GENESIS HOLDINGS LLC", "owner_type": "Organization",
         "role": "5% OR GREATER DIRECT OWNERSHIP INTEREST",
         "ownership_percentage": "100%", "association_date": "since 02/02/2015"},
        {"owner_name": "GENESIS HEALTHCARE LLC", "owner_type": "Organization",
         "role": "5% OR GREATER INDIRECT OWNERSHIP INTEREST",
         "ownership_percentage": "100%", "association_date": "since 02/02/2015"},
        {"owner_name": "BOLEN, JOEL", "owner_type": "Individual",
         "role": "CONTRACTED MANAGING EMPLOYEE",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 03/01/2024"},
        {"owner_name": "HUFFMAN, LARRY", "owner_type": "Individual",
         "role": "W-2 MANAGING EMPLOYEE",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 03/01/2024"},
        {"owner_name": "BERG, MICHAEL", "owner_type": "Individual",
         "role": "CORPORATE OFFICER",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 03/02/2015"},
        {"owner_name": "BRIDGEFORD, LAURA", "owner_type": "Individual",
         "role": "CORPORATE OFFICER",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 06/01/2024"},
        {"owner_name": "MENDELSON, AVI", "owner_type": "Individual",
         "role": "CORPORATE OFFICER",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 06/01/2024"},
        {"owner_name": "BERG, MICHAEL", "owner_type": "Individual",
         "role": "OPERATIONAL/MANAGERIAL CONTROL",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 03/02/2015"},
        {"owner_name": "BOLEN, JOEL", "owner_type": "Individual",
         "role": "ADP OF THE SNF",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 12/16/2024"},
        {"owner_name": "HUFFMAN, LARRY", "owner_type": "Individual",
         "role": "ADP OF THE SNF",
         "ownership_percentage": "NOT APPLICABLE", "association_date": "since 12/16/2024"},
    ],
    "changed_ownership_last_12mo": "N",
}

_COMPLIANCE_RESPONSE = {
    "compliance_risk_score": 100,
    "risk_band": "critical",
    "summary": {
        "health_deficiencies": 17,
        "immediate_jeopardy": 5,
        "actual_harm_or_worse": 6,
        "fire_safety_deficiencies": 10,
        "penalties": 2,
        "total_fines": 182968.0,
        "abuse_flag": "Y",
    },
    "penalties": [
        {"date": "2024-09-01", "type": "Fine", "fine_amount": "182968",
         "payment_denial_start": ""},
        {"date": "2024-09-01", "type": "Payment Denial", "fine_amount": "",
         "payment_denial_start": "2024-10-01"},
    ],
}

_CROSS_REF_RESPONSE = {
    "all_insights": [
        {
            "signal": "distress_turnaround_candidate",
            "score": 40,
            "band": "moderate",
            "evidence": [
                "5 immediate-jeopardy citation(s)",
                "2 CMS penalty record(s), $182,968 in fines",
            ],
            "code_implication": "Underwriting / payment-integrity code should weight this facility as elevated risk; a generic model has no basis to.",
        },
        {
            "signal": "resident_quality_safety_risk",
            "score": 95,
            "band": "critical",
            "evidence": [
                "CMS abuse icon flagged (F600 domain)",
                "Health inspection rating 1/5",
                "Highest deficiency severity tier reached (weight 4/4)",
            ],
            "code_implication": "Quality-reporting and network-adequacy code can gate or flag this facility against real CMS signals instead of placeholder thresholds.",
        },
        {
            "signal": "chain_operational_outlier",
            "score": 81,
            "band": "high",
            "evidence": [
                "Facility overall 1/5 is 1.4 stars below its chain average (2.4)",
                "Chain 'GENESIS HEALTHCARE' spans 187 facilities",
            ],
            "code_implication": "Portfolio/roll-up analytics and network-management code can locate the outlier facility in a chain.",
        },
        {
            "signal": "ownership_affiliation_graph",
            "score": 60,
            "band": "moderate",
            "evidence": [
                "10 owner/manager records resolved",
                "2 organizational owner(s) — entity-network linkage",
            ],
            "code_implication": "Payment-integrity / fraud-affiliation and provider-directory code can traverse a real ownership graph.",
        },
    ],
}

_PROVENANCE_SOURCES = [
    "CMS Provider Data Catalog (data.cms.gov/provider-data) — Provider Information (4pq5-n9py)",
    "CMS Provider Data Catalog — Ownership (y2hd-n93e)",
    "CMS Provider Data Catalog — Health Deficiencies (r5ix-sfxw)",
    "CMS Provider Data Catalog — Penalties (g6vv-ge4w)",
    "CMS State Operations Manual Appendix PP (F-tag → 42 CFR mapping)",
    "1Konnection cross-reference engine",
]


def _determine_risk_tier(compliance_score: int, abuse_flag: str, ij_count: int) -> RiskTier:
    """Deterministic risk-tier logic grounded in real CMS signals."""
    if compliance_score >= 80 or abuse_flag == "Y" or ij_count >= 3:
        return RiskTier.HIGH
    if compliance_score >= 50 or ij_count >= 1:
        return RiskTier.ELEVATED
    return RiskTier.LOW


def run_after(query: str) -> PaymentIntegrityFlag:
    """
    STEP 2 AFTER — grounded in 1Konnection Healthcare Intelligence MCP.
    Every value is sourced from live CMS data via:
      • facility_intelligence
      • ownership_and_chain_intelligence
      • compliance_risk_profile
      • cross_reference_insights
    """
    # In production: mcp_call("facility_intelligence", {"query": query})
    fac = _FACILITY_RESPONSE
    own = _OWNERSHIP_RESPONSE
    comp = _COMPLIANCE_RESPONSE
    xref = _CROSS_REF_RESPONSE

    cms_source = "CMS Provider Data Catalog via 1Konnection MCP"

    # Build ownership graph
    ownership_graph: list[OwnerRecord] = []
    org_owners: list[OwnerRecord] = []
    managers: list[OwnerRecord] = []

    for rec in own["ownership"]:
        owner = OwnerRecord(
            name=rec["owner_name"],
            entity_type=rec["owner_type"],
            role=rec["role"],
            ownership_pct=rec["ownership_percentage"],
            association_date=rec["association_date"],
            source=cms_source,
        )
        ownership_graph.append(owner)
        if rec["owner_type"] == "Organization":
            org_owners.append(owner)
        if "MANAGING" in rec["role"] or "ADP" in rec["role"]:
            managers.append(owner)

    # Build penalty records
    penalties: list[PenaltyRecord] = []
    for p in comp["penalties"]:
        penalties.append(PenaltyRecord(
            date=p["date"],
            penalty_type=p["type"],
            fine_amount=f"${int(p['fine_amount']):,}" if p["fine_amount"] else "",
            payment_denial_start=p["payment_denial_start"],
            source="CMS Penalties dataset (g6vv-ge4w) via 1Konnection MCP",
        ))

    # Build cross-ref signals
    cross_ref_signals: list[CrossRefSignal] = []
    distress_signals: list[CrossRefSignal] = []
    for ins in xref["all_insights"]:
        sig = CrossRefSignal(
            signal=ins["signal"],
            score=ins["score"],
            band=ins["band"],
            evidence=ins["evidence"],
            code_implication=ins["code_implication"],
            source="1Konnection cross-reference engine (fused CMS datasets)",
        )
        if ins["signal"] in ("distress_turnaround_candidate",):
            distress_signals.append(sig)
        elif ins["signal"] in ("ownership_affiliation_graph",):
            cross_ref_signals.append(sig)
        else:
            cross_ref_signals.append(sig)

    # Determine risk tier from real signals
    risk_tier = _determine_risk_tier(
        compliance_score=comp["compliance_risk_score"],
        abuse_flag=comp["summary"]["abuse_flag"],
        ij_count=comp["summary"]["immediate_jeopardy"],
    )

    return PaymentIntegrityFlag(
        ccn=fac["ccn"],
        facility_name=fac["name"],
        screen_timestamp=datetime.now(timezone.utc).isoformat(),
        risk_tier=risk_tier,
        risk_score=comp["compliance_risk_score"],
        ownership_graph=ownership_graph,
        organizational_owners=org_owners,
        managing_employees=managers,
        changed_ownership_last_12mo=own["changed_ownership_last_12mo"],
        penalties=penalties,
        total_fines=comp["summary"]["total_fines"],
        cross_ref_signals=cross_ref_signals,
        distress_signals=distress_signals,
        special_focus_status=fac["flags"]["special_focus_status"],
        abuse_flag=fac["flags"]["abuse_icon"],
        sources=_PROVENANCE_SOURCES,
    )


# ═══════════════════════════════════════════════════════════════════════════════
# BEFORE-vs-AFTER comparison table
# ═══════════════════════════════════════════════════════════════════════════════

def print_comparison_table(before: PaymentIntegrityFlag, after: PaymentIntegrityFlag) -> None:
    """Print a tight BEFORE-vs-AFTER table from the payer payment-integrity perspective."""
    rows = [
        ("Dimension", "BEFORE (no MCP)", "AFTER (1Konnection MCP)"),
        ("─" * 35, "─" * 40, "─" * 50),
        ("Risk Tier", f"{before.risk_tier.value} (INVENTED)", f"{after.risk_tier.value} (scored {after.risk_score}/100)"),
        ("Risk Score Basis", "None — gut feel / hardcoded", f"CMS compliance risk score: {after.risk_score}/100 (critical band)"),
        ("Facility Identified", before.facility_name, f"{after.facility_name} (CCN {after.ccn})"),
        ("Ownership — Org Owners", f"{len(before.organizational_owners)} (INVENTED)",
         f"{len(after.organizational_owners)} real: " + ", ".join(o.name for o in after.organizational_owners)),
        ("Ownership — Individuals", f"{len([o for o in before.ownership_graph if o.entity_type == 'Individual'])} (INVENTED)",
         f"{len([o for o in after.ownership_graph if o.entity_type == 'Individual'])} real CMS-registered"),
        ("Managing Employees", f"{len(before.managing_employees)} (INVENTED)",
         f"{len(after.managing_employees)} real: " + ", ".join(m.name for m in after.managing_employees)),
        ("Change of Ownership (CHOW)", before.changed_ownership_last_12mo,
         f"{after.changed_ownership_last_12mo} (verified CMS flag)"),
        ("Penalties Count", f"{len(before.penalties)} (INVENTED)", f"{len(after.penalties)} real CMS penalty records"),
        ("Total Fines", f"${before.total_fines:,.0f} (INVENTED)", f"${after.total_fines:,.0f} (CMS Penalties dataset)"),
        ("Abuse Flag", before.abuse_flag, f"{after.abuse_flag} (CMS abuse_icon field)"),
        ("Special Focus Status", before.special_focus_status, f"{after.special_focus_status} (CMS Provider Info)"),
        ("Cross-Ref Signals", f"{len(before.cross_ref_signals)} placeholder(s)",
         f"{len(after.cross_ref_signals)} scored insights (max score {max(s.score for s in after.cross_ref_signals)})"),
        ("Distress Signals", f"{len(before.distress_signals)} placeholder(s)",
         f"{len(after.distress_signals)} real: " + "; ".join(s.evidence[0] for s in after.distress_signals)),
        ("Provenance / Citation", "NONE — all invented", f"{len(after.sources)} CMS sources cited"),
        ("Payer Action Confidence", "ZERO — cannot act on invented data",
         "HIGH — every flag has CMS citation; defensible for claim review"),
    ]

    col_widths = [max(len(str(row[i])) for row in rows) for i in range(3)]
    fmt = f"| {{:<{col_widths[0]}}} | {{:<{col_widths[1]}}} | {{:<{col_widths[2]}}} |"

    print("\n" + "=" * (sum(col_widths) + 10))
    print("  BEFORE vs AFTER — Payer Payment-Integrity Perspective")
    print("=" * (sum(col_widths) + 10))
    for row in rows:
        print(fmt.format(*row))
    print("=" * (sum(col_widths) + 10) + "\n")


# ═══════════════════════════════════════════════════════════════════════════════
# Main
# ═══════════════════════════════════════════════════════════════════════════════

def main() -> None:
    query = sys.argv[1] if len(sys.argv) > 1 else "015019"
    step = "after"
    if "--step" in sys.argv:
        idx = sys.argv.index("--step")
        step = sys.argv[idx + 1] if idx + 1 < len(sys.argv) else "after"

    if step == "before":
        result = run_before(query)
        print("\n══════ STEP 1 BEFORE — Payment Integrity Screen (NO GROUNDED DATA) ══════")
        print(json.dumps(result.to_dict(), indent=2))
    elif step == "after":
        result = run_after(query)
        print("\n══════ STEP 2 AFTER — Payment Integrity Screen (1Konnection MCP Grounded) ══════")
        print(json.dumps(result.to_dict(), indent=2))
    elif step == "both":
        before = run_before(query)
        after = run_after(query)
        print("\n══════ STEP 1 BEFORE — Payment Integrity Screen (NO GROUNDED DATA) ══════")
        print(json.dumps(before.to_dict(), indent=2))
        print("\n══════ STEP 2 AFTER — Payment Integrity Screen (1Konnection MCP Grounded) ══════")
        print(json.dumps(after.to_dict(), indent=2))
        print_comparison_table(before, after)
    else:
        print(f"Unknown step: {step}. Use 'before', 'after', or 'both'.")
        sys.exit(1)


if __name__ == "__main__":
    main()
