# Consolidated guidance: suite results and the head to head (2026-11-14)

The guidance on branch `interpreter-guidance` after the three testers' work was merged
(docs/plain-interface-design.md, section 18).

- `cases-first.md` / `.edn`: the case suite under `--approach first`, interpreter at low effort,
  repeat 2: 171/172.
- `cases-chain-medium.md` / `.edn`: under `--approach chain --effort medium`, repeat 2: 169/172.
  This run was made before the chain guidance said that nothing follows a search in a chain;
  the cases that failed were rerun after it (14/15, `old-test-runs/plain-cases-chain-search-stop-*`).
- `h2h-first.md`, `h2h-chain-medium.md`: run reports of the two 8-round plays of
  claudeworth-small. They were played before the guide's "other people are not handled" and the
  chain's rule about searches, which came of reading them.

The run directories are in this worktree's `old-test-runs/` (`plain-h2h-*`, `plain-cases-final-*`,
`plain-cases-consolidated-*`, and the small reruns).
