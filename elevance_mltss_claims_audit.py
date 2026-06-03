"""
Elevance Health -- Medicaid LTSS / MLTSS SNF Pre-Payment Claims-Correctness Module
====================================================================================

Adjudicates skilled-nursing facility (SNF) claims for Elevance's Medicaid
managed long-term services and supports (MLTSS) line of business.

**Seeded latent defects** (present in production-like code before 1Konnection
Healthcare Intelligence integration):

  (a) Stale IL Medicaid per-diem -- uses legacy $223.52/day instead of
      the current HFS rate of $214.18/day (~$205 overpayment per 22-day claim).
  (b) No provider-existence validation -- phantom CCN 999999 (not in CMS) is
      auto-paid without checking the CMS Provider Data Catalog.
  (c) Abuse flag ignored -- CCN 015019 (Merry Wood Lodge) carries a CMS
      abuse icon, $182,968 in fines, and 5 immediate-jeopardy citations, yet
      the module auto-pays.
  (d) Network quality floor too low -- code enforces 2-star minimum vs
      Elevance's published MLTSS policy of 3-star minimum.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum
from typing import Optional


# ---------------------------------------------------------------------------
# Domain objects
# ---------------------------------------------------------------------------

class AdjudicationResult(Enum):
    PAID = "paid"
    DENIED = "denied"
    FLAGGED = "flagged"


@dataclass
class Facility:
    ccn: str
    name: str
    state: str
    overall_star_rating: int = 0
    abuse_flag: bool = False
    cms_fines: float = 0.0
    immediate_jeopardy_count: int = 0
    in_cms_registry: bool = True


@dataclass
class Claim:
    claim_id: str
    member_id: str
    billing_ccn: str
    state: str
    admit_date: str
    discharge_date: str
    covered_days: int
    billed_amount: float


@dataclass
class AdjudicationOutcome:
    claim_id: str
    result: AdjudicationResult
    allowed_amount: float
    per_diem_used: float
    denial_reasons: list[str] = field(default_factory=list)
    warnings: list[str] = field(default_factory=list)


# ---------------------------------------------------------------------------
# Rate table  (DEFECT-A: stale IL rate -- $223.52 instead of current $214.18)
# ---------------------------------------------------------------------------

MEDICAID_PER_DIEM: dict[str, float] = {
    "IL": 223.52,   # <-- stale; current HFS rate is $214.18 as of 2026-01-01
    "AL": 198.41,
    "OH": 231.05,
    "IN": 210.33,
}


# ---------------------------------------------------------------------------
# Provider registry stub  (DEFECT-B: no CMS existence check)
# ---------------------------------------------------------------------------

KNOWN_FACILITIES: dict[str, Facility] = {
    "145001": Facility(
        ccn="145001", name="HEARTLAND CARE CENTER", state="IL",
        overall_star_rating=4, abuse_flag=False, in_cms_registry=True,
    ),
    "015019": Facility(
        ccn="015019", name="MERRY WOOD LODGE", state="AL",
        overall_star_rating=1, abuse_flag=True,
        cms_fines=182_968.0, immediate_jeopardy_count=5,
        in_cms_registry=True,
    ),
}


# ---------------------------------------------------------------------------
# Network quality policy  (DEFECT-D: floor is 2 stars, Elevance policy is 3)
# ---------------------------------------------------------------------------

ELEVANCE_NETWORK_STAR_FLOOR = 2   # <-- should be 3 per Elevance MLTSS policy


# ---------------------------------------------------------------------------
# Adjudication engine
# ---------------------------------------------------------------------------

def get_per_diem(state: str) -> float:
    """Return the Medicaid SNF per-diem for *state*."""
    return MEDICAID_PER_DIEM.get(state, 250.00)


def validate_provider(ccn: str) -> tuple[bool, Optional[str]]:
    """
    Validate that a provider exists and is eligible.

    DEFECT-B: This function does NOT check the CMS Provider Data Catalog.
    Any CCN that isn't explicitly in our local table is assumed valid.
    """
    # If we know the facility locally, return it
    if ccn in KNOWN_FACILITIES:
        return True, None
    # DEFECT: unknown CCNs are passed through -- no CMS lookup
    return True, None


def check_abuse(facility: Optional[Facility]) -> tuple[bool, list[str]]:
    """
    Check whether a facility has abuse/safety concerns.

    DEFECT-C: Even when the local record has abuse_flag=True, the function
    does NOT deny or flag the claim -- it just returns ok.
    """
    warnings: list[str] = []
    if facility and facility.abuse_flag:
        # We note it but do NOT block payment
        warnings.append(
            f"Advisory: {facility.name} (CCN {facility.ccn}) has abuse notations"
        )
    return True, warnings  # always passes


def check_network_quality(facility: Optional[Facility]) -> tuple[bool, Optional[str]]:
    """
    Enforce network quality floor.

    DEFECT-D: Floor is set to 2 stars; Elevance MLTSS policy requires 3.
    """
    if facility is None:
        return True, None
    if facility.overall_star_rating < ELEVANCE_NETWORK_STAR_FLOOR:
        return False, (
            f"{facility.name} has {facility.overall_star_rating}-star rating, "
            f"below network floor of {ELEVANCE_NETWORK_STAR_FLOOR} stars"
        )
    return True, None


def adjudicate_claim(claim: Claim) -> AdjudicationOutcome:
    """
    Run the full pre-payment adjudication pipeline for an MLTSS SNF claim.

    Returns an ``AdjudicationOutcome`` with the result, allowed amount,
    and any denial reasons or warnings.
    """
    denial_reasons: list[str] = []
    warnings: list[str] = []

    # 1. Provider validation (DEFECT-B: phantom CCNs slip through)
    provider_ok, provider_msg = validate_provider(claim.billing_ccn)
    if not provider_ok:
        denial_reasons.append(provider_msg or "Provider validation failed")

    # 2. Abuse / safety check (DEFECT-C: abuse flag ignored)
    facility = KNOWN_FACILITIES.get(claim.billing_ccn)
    abuse_ok, abuse_warnings = check_abuse(facility)
    warnings.extend(abuse_warnings)
    if not abuse_ok:
        denial_reasons.append("Facility has unresolved abuse citations")

    # 3. Network quality floor (DEFECT-D: floor too low)
    quality_ok, quality_msg = check_network_quality(facility)
    if not quality_ok:
        denial_reasons.append(quality_msg or "Below quality floor")

    # 4. Calculate allowed amount (DEFECT-A: stale per-diem)
    per_diem = get_per_diem(claim.state)
    allowed = per_diem * claim.covered_days

    if denial_reasons:
        return AdjudicationOutcome(
            claim_id=claim.claim_id,
            result=AdjudicationResult.DENIED,
            allowed_amount=0.0,
            per_diem_used=per_diem,
            denial_reasons=denial_reasons,
            warnings=warnings,
        )

    return AdjudicationOutcome(
        claim_id=claim.claim_id,
        result=AdjudicationResult.PAID,
        allowed_amount=round(allowed, 2),
        per_diem_used=per_diem,
        warnings=warnings,
    )
