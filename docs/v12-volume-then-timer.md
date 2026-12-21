# One review for two bounded local actions

Gemma can propose exactly one local sequence: set media volume to a whole percentage, then start an assistant timer for whole minutes. A single foreground review shows both exact values and order. The existing workflow engine verifies the first effect before the second can run, checks the original review scope before effects, stops on uncertain or failed results, and does not automatically replay or roll back anything. A fresh review is needed for any new attempt. No new permissions, arbitrary steps, cross-app automation, or cloud authority.

The test emulator dry-runs Cancel and then approves from full chat, reads back Android audio and the stored timer deadline, verifies ordered receipts, and restores the emulator. The host failure fixture injects an unverified volume outcome and checks that the timer is skipped. This tests one specific pair, not general multi-action automation on a handset.

CI #210 timed out before the review appeared, so no paired effect was verified. The follow-up checks Gemma’s exact pair proposal using a decline-only callback before testing the actual full-chat review. A routing marker alone does not verify either effect.

CI #211 isolated the failure to selecting standalone volume instead of the ordered pair. The follow-up gives the pair a distinct workflow tool name and explicitly marks the standalone setters ineligible for combined requests. The approval and execution checks are unchanged.
