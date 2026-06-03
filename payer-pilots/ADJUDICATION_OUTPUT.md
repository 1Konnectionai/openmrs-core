# Adjudication Output — Payer Pilot 4 (Two-MCP Fusion)

```
========================================================================================
  SNF Pre-Payment Claims Adjudicator  --  Two-MCP Fusion
  MCP-1: Plan Internal Systems (demo)  |  MCP-2: 1Konnection Healthcare Intelligence
========================================================================================

CLAIM CLM-1001
  Member: M-2001  |  CCN: 145026  |  Days: 22  |  Billed: $4,917.44
----------------------------------------------------------------------------------------
  [BEFORE  (Internal-only)]
    Decision        : PAY
    Allowed amount  : $4,917.44
    Per-diem used   : $223.52/day
    Days            : 22
    Dollars caught  : $0.00
    Reason          : Eligible + in-network; pay at contracted $223.52/day
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract

  [AFTER   (Internal + 1Konnection)]
    Decision        : PAY
    Allowed amount  : $4,711.96
    Per-diem used   : $214.18/day
    Days            : 22
    Dollars caught  : $205.48
    Reason          : Eligible + in-network; repriced from stale contract $223.52/day to current IL Medicaid $214.18/day (YoY -4.18%)
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract
      - 1Konnection -> facility_intelligence
      - 1Konnection -> medicaid_reimbursement


CLAIM CLM-1002
  Member: M-2002  |  CCN: 015019  |  Days: 30  |  Billed: $15,000.00
----------------------------------------------------------------------------------------
  [BEFORE  (Internal-only)]
    Decision        : PAY
    Allowed amount  : $15,000.00
    Per-diem used   : $500.0/day
    Days            : 30
    Dollars caught  : $0.00
    Reason          : Eligible + in-network; pay at contracted $500.0/day
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract

  [AFTER   (Internal + 1Konnection)]
    Decision        : PEND
    Allowed amount  : $0.00
    Per-diem used   : n/a
    Days            : 30
    Dollars caught  : $15,000.00
    Reason          : Payment-integrity hold: provider flagged by 1Konnection
    Integrity flags :
      - ABUSE FLAG: CMS abuse icon active (risk score 100/critical)
      - IMMEDIATE JEOPARDY: 5 IJ citations
      - CMS FINES: $182,968 across 2 penalties
      - INSIGHT [CRITICAL]: resident_quality_safety_risk (score 95)
      - INSIGHT [HIGH]: chain_operational_outlier (score 81)
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract
      - 1Konnection -> facility_intelligence
      - 1Konnection -> compliance_risk_profile
      - 1Konnection -> cross_reference_insights


CLAIM CLM-1003
  Member: M-2003  |  CCN: 145026  |  Days: 20  |  Billed: $4,470.40
----------------------------------------------------------------------------------------
  [BEFORE  (Internal-only)]
    Decision        : DENY
    Allowed amount  : $0.00
    Per-diem used   : n/a
    Days            : 20
    Dollars caught  : $4,470.40
    Reason          : Member M-2003 not eligible (coverage lapsed 2025-09-30)
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract

  [AFTER   (Internal + 1Konnection)]
    Decision        : DENY
    Allowed amount  : $0.00
    Per-diem used   : n/a
    Days            : 20
    Dollars caught  : $4,470.40
    Reason          : Member M-2003 not eligible (coverage lapsed 2025-09-30)
    Sources         :
      - Plan Internal Systems -> get_claim
      - Plan Internal Systems -> get_member_eligibility
      - Plan Internal Systems -> get_network_contract

========================================================================================
  SUMMARY: BEFORE vs AFTER
========================================================================================
  Claim        BEFORE Decision      BEFORE Allowed AFTER Decision        AFTER Allowed   $ Caught by Fusion
  ------------------------------------------------------------------------------------------------------
  CLM-1001     PAY                       $4,917.44 PAY                       $4,711.96              $205.48
  CLM-1002     PAY                      $15,000.00 PEND                          $0.00           $15,000.00
  CLM-1003     DENY                          $0.00 DENY                          $0.00                $0.00
  ------------------------------------------------------------------------------------------------------

  KEY INSIGHT: The claim internal systems AUTO-PAY ($15,000.00) is the one
  1Konnection FLAGS (abuse, $182,968 fines, 5 IJ) -- you need BOTH MCPs.

========================================================================================
```
