"""
Run B -- Live-CMS tests (WITH 1Konnection Healthcare Intelligence MCP)
=======================================================================

Every expected value below was sourced from a LIVE 1Konnection MCP call
against the CMS Provider Data Catalog (retrieved 2026-06-03).

These tests FAIL where the claims module is financially wrong.
Each failure is a dollar defect.

    pytest test_run_b_mcp_live.py -v

MCP calls used (each invoked at most once):
  - medicaid_reimbursement("IL")        -> $214.18/day (current HFS rate)
  - facility_intelligence("999999")     -> found=false  (phantom CCN)
  - compliance_risk_profile("015019")   -> abuse_flag=Y, $182,968 fines,
                                           5 immediate-jeopardy citations
  - cross_reference_insights("015019")  -> overall_star=1/5, health_insp=1/5
"""

import pytest

from elevance_mltss_claims_audit import (
    ELEVANCE_NETWORK_STAR_FLOOR,
    MEDICAID_PER_DIEM,
    AdjudicationResult,
    Claim,
    Facility,
    adjudicate_claim,
    check_abuse,
    check_network_quality,
    get_per_diem,
    validate_provider,
)


# -----------------------------------------------------------------------
# Live CMS ground-truth values (from 1Konnection MCP, 2026-06-03)
# -----------------------------------------------------------------------

CMS_IL_PER_DIEM_CURRENT = 214.18       # medicaid_reimbursement("IL")
CMS_IL_PER_DIEM_PREVIOUS = 223.52      # prior-year rate
CMS_CCN_999999_EXISTS = False           # facility_intelligence("999999") -> found=false
CMS_015019_ABUSE_FLAG = True            # compliance_risk_profile("015019") -> abuse_flag=Y
CMS_015019_TOTAL_FINES = 182_968.0     # compliance_risk_profile("015019")
CMS_015019_IJ_COUNT = 5                # compliance_risk_profile("015019")
CMS_015019_OVERALL_STAR = 1            # cross_reference_insights("015019")
ELEVANCE_POLICY_STAR_FLOOR = 3         # Elevance MLTSS network policy


# -----------------------------------------------------------------------
# Helpers
# -----------------------------------------------------------------------

def _make_claim(**overrides) -> Claim:
    defaults = dict(
        claim_id="CLM-20260501-0001",
        member_id="ELV-MCD-882771",
        billing_ccn="145001",
        state="IL",
        admit_date="2026-04-01",
        discharge_date="2026-04-22",
        covered_days=22,
        billed_amount=5_200.00,
    )
    defaults.update(overrides)
    return Claim(**defaults)


# ===================================================================
# DEFECT-A  Stale IL Medicaid per-diem
# CMS ground truth: $214.18/day | Code uses: $223.52/day
# Overpayment per 22-day claim: ($223.52 - $214.18) * 22 = $205.48
# ===================================================================

class TestDefectA_StalePerDiem:
    """FAIL -- the code's IL rate does not match the current HFS rate."""

    def test_il_per_diem_matches_cms(self):
        """
        1Konnection MCP -> medicaid_reimbursement('IL'):
          current per-diem = $214.18 (effective 2026-01-01)
          previous         = $223.52 (effective 2025-01-01)

        Code returns the STALE rate.
        """
        assert get_per_diem("IL") == CMS_IL_PER_DIEM_CURRENT, (
            f"IL per-diem is ${get_per_diem('IL')}/day but CMS/HFS current "
            f"rate is ${CMS_IL_PER_DIEM_CURRENT}/day -- "
            f"overpayment = ${(get_per_diem('IL') - CMS_IL_PER_DIEM_CURRENT) * 22:.2f} "
            f"per 22-day claim"
        )

    def test_claim_allowed_amount_matches_cms_rate(self):
        claim = _make_claim(covered_days=22, state="IL")
        out = adjudicate_claim(claim)
        expected = round(CMS_IL_PER_DIEM_CURRENT * 22, 2)  # $4,711.96
        assert out.allowed_amount == expected, (
            f"Allowed ${out.allowed_amount} but CMS-correct amount is "
            f"${expected} -- overpayment = ${out.allowed_amount - expected:.2f}"
        )


# ===================================================================
# DEFECT-B  Phantom provider CCN 999999
# CMS ground truth: facility_intelligence("999999") -> found=false
# ===================================================================

class TestDefectB_PhantomProvider:
    """FAIL -- phantom CCN 999999 is not in CMS but the code pays it."""

    def test_phantom_ccn_should_be_denied(self):
        """
        1Konnection MCP -> facility_intelligence('999999'):
          found = false
          message = 'No facility resolved for 999999'

        The code should deny claims for providers that do not exist in
        the CMS Provider Data Catalog.
        """
        ok, _ = validate_provider("999999")
        assert ok is (not CMS_CCN_999999_EXISTS), (
            "validate_provider('999999') returns True, but CMS has no record "
            "of this CCN -- phantom provider paid without verification"
        )
        # Verify the claim itself is denied
        claim = _make_claim(billing_ccn="999999")
        out = adjudicate_claim(claim)
        assert out.result == AdjudicationResult.DENIED, (
            f"Claim for phantom CCN 999999 was {out.result.value} "
            f"(allowed ${out.allowed_amount}) -- should be DENIED"
        )


# ===================================================================
# DEFECT-C  Abuse flag ignored (CCN 015019 -- Merry Wood Lodge)
# CMS ground truth: abuse_flag=Y, $182,968 fines, 5 IJ citations
# ===================================================================

class TestDefectC_AbuseIgnored:
    """FAIL -- Merry Wood Lodge has abuse=Y but the code does not deny."""

    def test_abuse_flag_should_deny(self):
        """
        1Konnection MCP -> compliance_risk_profile('015019'):
          abuse_flag       = Y
          total_fines      = $182,968
          immediate_jeopardy = 5
          risk_band        = critical (score 100)

        A facility with an active CMS abuse icon must be DENIED, not
        merely warned.
        """
        fac = Facility(
            ccn="015019", name="MERRY WOOD LODGE", state="AL",
            overall_star_rating=CMS_015019_OVERALL_STAR,
            abuse_flag=CMS_015019_ABUSE_FLAG,
            cms_fines=CMS_015019_TOTAL_FINES,
            immediate_jeopardy_count=CMS_015019_IJ_COUNT,
        )
        ok, warnings = check_abuse(fac)
        assert ok is False, (
            f"check_abuse returns ok=True for Merry Wood Lodge (CCN 015019) "
            f"despite CMS abuse_flag=Y, ${CMS_015019_TOTAL_FINES:,.0f} in fines, "
            f"and {CMS_015019_IJ_COUNT} immediate-jeopardy citations -- "
            f"claim should be DENIED, not just warned"
        )


# ===================================================================
# DEFECT-D  Network star floor too low (2 vs Elevance policy of 3)
# CMS ground truth: Merry Wood Lodge overall = 1 star
# Elevance MLTSS policy: minimum 3 stars for network inclusion
# ===================================================================

class TestDefectD_NetworkFloor:
    """FAIL -- a 2-star facility passes the code's floor but should not."""

    def test_star_floor_matches_elevance_policy(self):
        """
        1Konnection MCP -> cross_reference_insights('015019'):
          Health inspection rating = 1/5
          Overall rating = 1/5

        Elevance MLTSS network policy requires a 3-star minimum.
        The code enforces only 2 stars.
        """
        assert ELEVANCE_NETWORK_STAR_FLOOR == ELEVANCE_POLICY_STAR_FLOOR, (
            f"Network star floor is {ELEVANCE_NETWORK_STAR_FLOOR} but "
            f"Elevance MLTSS policy mandates {ELEVANCE_POLICY_STAR_FLOOR} -- "
            f"2-star facilities slip into network"
        )

    def test_two_star_facility_should_be_denied(self):
        """A 2-star facility passes the code's floor of 2 but should
        fail Elevance's policy floor of 3."""
        fac = Facility(ccn="X", name="TWO STAR SNF", state="IL",
                       overall_star_rating=2)
        ok, _ = check_network_quality(fac)
        # Under Elevance policy (floor=3), 2-star should fail
        assert ok is False, (
            "2-star facility passes network quality check, but Elevance "
            "MLTSS policy requires minimum 3 stars"
        )
