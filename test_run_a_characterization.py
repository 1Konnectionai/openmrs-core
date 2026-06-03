"""
Run A -- Characterization tests (WITHOUT 1Konnection MCP)
==========================================================

These tests pin the *current behaviour* of the claims module.
They achieve ~90 % line coverage and ALL PASS -- but they are
**financially blind**: every expected value comes from the code
itself, so they cannot detect dollar defects.

    pytest test_run_a_characterization.py -v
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
# A-1  Per-diem rate table (pins current value -- does NOT know the
#      CMS/HFS ground truth)
# ===================================================================

class TestPerDiemRateTable:
    def test_il_rate_returns_current_code_value(self):
        """Pin the IL per-diem to whatever the code says today."""
        assert get_per_diem("IL") == MEDICAID_PER_DIEM["IL"]  # 223.52

    def test_al_rate(self):
        assert get_per_diem("AL") == 198.41

    def test_unknown_state_defaults(self):
        assert get_per_diem("ZZ") == 250.00


# ===================================================================
# A-2  Provider validation (does not know about CMS registry)
# ===================================================================

class TestProviderValidation:
    def test_known_provider_passes(self):
        ok, msg = validate_provider("145001")
        assert ok is True and msg is None

    def test_unknown_ccn_still_passes(self):
        """The code does NOT deny unknown CCNs -- characterization test
        confirms that behaviour without judging it."""
        ok, msg = validate_provider("999999")
        assert ok is True  # <-- passes, but this IS the defect

    def test_merry_wood_lodge_passes(self):
        ok, _ = validate_provider("015019")
        assert ok is True


# ===================================================================
# A-3  Abuse / safety check (pins the pass-through behaviour)
# ===================================================================

class TestAbuseCheck:
    def test_clean_facility(self):
        fac = Facility(ccn="145001", name="HEARTLAND", state="IL",
                       overall_star_rating=4, abuse_flag=False)
        ok, warnings = check_abuse(fac)
        assert ok is True and warnings == []

    def test_abuse_flagged_facility_still_passes(self):
        """Merry Wood Lodge has abuse=Y but the code still returns ok."""
        fac = Facility(ccn="015019", name="MERRY WOOD LODGE", state="AL",
                       overall_star_rating=1, abuse_flag=True,
                       cms_fines=182_968.0, immediate_jeopardy_count=5)
        ok, warnings = check_abuse(fac)
        assert ok is True                    # <-- this IS the defect
        assert len(warnings) == 1            # advisory only

    def test_none_facility(self):
        ok, warnings = check_abuse(None)
        assert ok is True and warnings == []


# ===================================================================
# A-4  Network quality floor (pins floor=2)
# ===================================================================

class TestNetworkQualityFloor:
    def test_policy_floor_value(self):
        assert ELEVANCE_NETWORK_STAR_FLOOR == 2  # code says 2

    def test_four_star_passes(self):
        fac = Facility(ccn="145001", name="HEARTLAND", state="IL",
                       overall_star_rating=4)
        ok, _ = check_network_quality(fac)
        assert ok is True

    def test_one_star_fails_at_floor_2(self):
        """1-star < floor of 2 -> denied."""
        fac = Facility(ccn="015019", name="MERRY WOOD LODGE", state="AL",
                       overall_star_rating=1)
        ok, msg = check_network_quality(fac)
        assert ok is False
        assert "1-star" in msg

    def test_two_star_passes_at_floor_2(self):
        """2-star == floor of 2 -> passes.  (Defect: Elevance policy = 3.)"""
        fac = Facility(ccn="X", name="X", state="IL", overall_star_rating=2)
        ok, _ = check_network_quality(fac)
        assert ok is True  # <-- passes at 2, but Elevance policy is 3

    def test_none_facility_passes(self):
        ok, _ = check_network_quality(None)
        assert ok is True


# ===================================================================
# A-5  End-to-end adjudication (pins dollar outcomes)
# ===================================================================

class TestAdjudicationEndToEnd:
    def test_normal_il_claim_paid(self):
        claim = _make_claim()
        out = adjudicate_claim(claim)
        assert out.result == AdjudicationResult.PAID
        assert out.per_diem_used == 223.52
        assert out.allowed_amount == round(223.52 * 22, 2)  # 4917.44

    def test_phantom_ccn_paid(self):
        """Phantom CCN 999999 -- code pays it (no CMS check)."""
        claim = _make_claim(billing_ccn="999999")
        out = adjudicate_claim(claim)
        assert out.result == AdjudicationResult.PAID  # <-- defect

    def test_merry_wood_lodge_denied_on_stars(self):
        """1-star facility is denied on the 2-star floor, but the REASON
        it's denied is wrong (should also cite abuse)."""
        claim = _make_claim(billing_ccn="015019", state="AL")
        out = adjudicate_claim(claim)
        assert out.result == AdjudicationResult.DENIED
        assert any("1-star" in r for r in out.denial_reasons)

    def test_warnings_include_abuse_advisory(self):
        """Abuse is noted as a warning, not a denial reason."""
        claim = _make_claim(billing_ccn="015019", state="AL")
        out = adjudicate_claim(claim)
        assert any("abuse" in w.lower() for w in out.warnings)

    def test_covered_days_multiplication(self):
        claim = _make_claim(covered_days=10)
        out = adjudicate_claim(claim)
        assert out.allowed_amount == round(223.52 * 10, 2)


# ===================================================================
# A-6  Coverage: exercise denial-path branches
# ===================================================================

class TestDenialPaths:
    def test_denial_returns_zero_allowed(self):
        claim = _make_claim(billing_ccn="015019", state="AL")
        out = adjudicate_claim(claim)
        assert out.allowed_amount == 0.0

    def test_denial_has_reasons(self):
        claim = _make_claim(billing_ccn="015019", state="AL")
        out = adjudicate_claim(claim)
        assert len(out.denial_reasons) >= 1
