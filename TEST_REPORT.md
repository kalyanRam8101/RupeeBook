# RupeeBook synthetic test report

**Run date:** 2026-12-06  
**Result:** 43/43 parser use cases passed; Android 14 emulator checks passed for the listed synthetic flows, five account identifiers, bank breakdowns, and all four dashboard tabs.

All alert text and amounts in this run were synthetic. No real messages, OTPs, card numbers, or bank accounts were used.

## Automated parser cases

Command: `./gradlew :app:assembleDebug :app:parserSmoke`  
Build result: **PASS**. Parser result: **43 synthetic alert use cases passed**.

| # | Use case | Expected result | Result |
|---:|---|---|:---:|
| 1 | Axis credit-card purchase with card suffix | Purchase, ₹50.00, card 4535 | PASS |
| 2 | Axis UPI debit from account 1234 | UPI debit, ₹100.02 | PASS |
| 3 | Axis account cash withdrawal | Debit, ₹500.00 | PASS |
| 4 | Axis debit-card spend | Debit, ₹75.00, card 1111 | PASS |
| 5 | Incoming Axis transfer marked “credited” from ALICE | Credit, ₹1,250.00, account 1234 | PASS |
| 6 | Incoming Axis transfer marked “received from” ALICE | Credit, ₹750.00, account 1234 | PASS |
| 7 | Incoming Axis transfer marked “money sent to you” | Credit, ₹250.00 | PASS |
| 8 | Incoming Axis transfer marked “transferred from” account 1234 | Credit, ₹300.00 | PASS |
| 9 | Axis cash deposit | Credit, ₹500.00, account 1234 | PASS |
| 10 | Axis credit-card refund | Refund, ₹50.00, card 4535 | PASS |
| 11 | Axis transfer to own account | Transfer, excluded from purchase totals | PASS |
| 12 | Axis scheduled autopay with due date | Upcoming autopay, ₹250.00, date normalized | PASS |
| 13 | Axis FASTag toll | Toll, ₹55.00, FASTag 1234 | PASS |
| 14 | Axis FASTag recharge | FASTag top-up, ₹500.00 | PASS |
| 15 | SBI Card purchase | Purchase, ₹350.00, card 9012 | PASS |
| 16 | SBI Card payment received | Card repayment, not purchase | PASS |
| 17 | SBI statement with total and minimum due | Statement due, ₹1,250.00, date normalized | PASS |
| 18 | SBI statement using “Amount Payable” | Statement due, ₹2,400.00 | PASS |
| 19 | SBI rewards credited | Credit, ₹125.00 | PASS |
| 20 | Axis amount prefixed by ₹ | Debit, ₹450.00 | PASS |
| 21 | Comma-separated amount with paise | Purchase, ₹12,345.67 | PASS |
| 22 | Available balance follows a debit amount | Captures ₹42.00 debit, excludes ₹800 balance | PASS |
| 23 | Axis UPI sender variant | Credit, ₹90.00 | PASS |
| 24 | Axis notification wording with card suffix | Purchase, ₹50.00, card 4535 | PASS |
| 25 | SBI notification wording for card repayment | Card repayment, ₹800.00 | PASS |
| 26 | SBI purchase without card suffix | Parsed, suffix remains blank for review | PASS |
| 27 | Axis transaction without instrument details | Parsed without guessing an instrument | PASS |
| 28 | OTP message containing amount/card-like text | Ignored | PASS |
| 29 | Failed transaction | Ignored | PASS |
| 30 | Declined transaction | Ignored | PASS |
| 31 | Unsuccessful transaction | Ignored | PASS |
| 32 | “Not debited” alert | Ignored | PASS |
| 33 | “Not processed” alert | Ignored | PASS |
| 34 | Amount present without a transaction verb | Ignored | PASS |
| 35 | Transaction verb without amount | Ignored | PASS |
| 36 | Zero amount | Ignored | PASS |
| 37 | Amount above parser limit | Ignored | PASS |
| 38 | Numeric SMS sender with bank-like body | Ignored | PASS |
| 39 | Unsupported bank SMS sender | Ignored | PASS |
| 40 | Unsupported notification bank name | Ignored | PASS |
| 41 | SBI statement missing total due | Ignored | PASS |
| 42 | Null SMS body | Ignored | PASS |
| 43 | Three synthetic purchases of ₹50 + ₹30 + ₹20 | Parsed total is ₹100.00 | PASS |

## Android 14 emulator checks

Test environment: `RupeeBookTest`, Android 14 / API 34 ARM64 AVD, Pixel 2 profile. SMS permissions were granted through RupeeBook’s disclosure and Android’s permission prompt. Notification access was enabled through Android Settings after RupeeBook’s notification-access disclosure.

| Use case | Observed result | Result |
|---|---|:---:|
| Live synthetic Axis purchase SMS while RupeeBook was backgrounded | One Purchase row, ₹50.00, card 4535 | PASS |
| Same transaction from an allowlisted Axis-package notification, with different wording but matching details | One ledger row; marked as paired across SMS and notification | PASS |
| Bank-like notification posted by an unallowlisted package | Ignored; ledger count and total unchanged | PASS |
| Reimport inbox after the paired SMS/notification event | 1 SMS checked, 0 new alerts; still one row | PASS |
| Incoming synthetic SMS: ₹725 credited from ALICE to account 1234 | One Credit row, ₹725.00 | PASS |
| Incoming credit amount included in spending totals | Credit remains visible as a credit; captured outflows remain ₹50.00 | PASS |
| Bank-like incoming SMS from a numeric sender | Ignored; ledger count unchanged | PASS |
| Reimport after the purchase, incoming credit, and ignored numeric-sender SMS | 3 SMS checked, 0 new alerts; ledger remains 2 rows | PASS |
| Sample dashboard button after visual update | Sample view opens and returns to the live ledger | PASS |
| Accounts tab | Opened captured-flow graph and SMS/notification access controls | PASS |
| Credit tab | Synthetic ₹725 incoming credit appeared under credits; did not inflate spending | PASS |
| Debit tab | Synthetic ₹50 purchase appeared under outgoing alerts | PASS |
| Upcoming tab | Explicit dated-payment list and empty state appeared when no future alert existed | PASS |
| Top navigation | Accounts, Credit, Debit and Upcoming tabs appeared under the brand and opened in place | PASS |
| Five account identifiers | Account graph listed Axis account 1234, Axis credit card 4535, Axis debit card 1111, Axis account 5678, and SBI Card 9012 separately | PASS |
| All-bank expenditure pie | Axis Bank ₹255.00 (42.1%) and SBI Card ₹350.00 (57.9%); ₹605.00 total | PASS |
| Incoming-credit exclusion | The ₹725.00 Axis account credit stayed out of the expenditure pie and debit total | PASS |
| Multi-account debit total | Debit tab rolled to ₹605.00 across four outgoing alerts | PASS |
| Reimport after synthetic account alerts | 6 SMS checked, 0 new supported alerts saved; no duplicate rows | PASS |
| Tab total animation | Headline totals rolled to the captured credit, debit, upcoming and spending totals on tab selection | PASS |
| Credit total by bank | ₹845.00 total: Axis Bank ₹725.00 and SBI Card ₹120.00 | PASS |
| Debit total by bank | ₹605.00 total: Axis Bank ₹255.00 and SBI Card ₹350.00 | PASS |
| Reimport after SBI Card refund alert | 7 SMS checked, 0 new supported alerts saved; totals unchanged | PASS |

The notification test used a temporary synthetic app with the allowlisted Axis package name; that test app was uninstalled afterward. This verifies package filtering and listener parsing, but does not verify notification wording from the real Axis or SBI Card apps. No real bank apps or accounts were used.

For the multi-account run, four temporary synthetic SMS alerts were injected into the emulator, including an SBI Card refund. The existing synthetic Axis purchase and incoming credit remained in the local test ledger. Bank totals and the five account identifiers were read back from the app UI and accessible chart descriptions; no production or personal records were involved.
