# Interpreter cases compared

- A: baseline-first-20261113-140554 {:approach :first, :git {:branch "interpreter-guidance", :commit "ebf7bde", :dirty? true}, :templates-digest "52a359ac3b93", :cases-digest "15f846bbd41c"}
- B: baseline-chain-present-guidance-20261113-141153 {:approach :chain, :git {:branch "interpreter-guidance", :commit "ebf7bde", :dirty? true}, :templates-digest "52a359ac3b93", :cases-digest "15f846bbd41c"}

| kind | A | B |
|---|---|---|
| absent-person | 6/6 (100%) | 6/6 (100%) |
| colour | 10/10 (100%) | 10/10 (100%) |
| free-then-final | 10/10 (100%) | 2/10 (20%) |
| go-then-act | 10/10 (100%) | 6/10 (60%) |
| journey | 6/6 (100%) | 6/6 (100%) |
| long-tail | 10/10 (100%) | 10/10 (100%) |
| not-in-view | 6/8 (75%) | 6/8 (75%) |
| reference-back | 6/6 (100%) | 6/6 (100%) |
| speech-question | 8/8 (100%) | 8/8 (100%) |
| speech-remark | 8/8 (100%) | 8/8 (100%) |
| stage-business | 12/12 (100%) | 12/12 (100%) |
| topic-only | 8/8 (100%) | 8/8 (100%) |
| two-finals | 6/6 (100%) | 6/6 (100%) |
| wait | 6/6 (100%) | 6/6 (100%) |
| wait-while-doing | 6/6 (100%) | 6/6 (100%) |
| walk | 4/4 (100%) | 4/4 (100%) |
| **total** | 122/124 (98%), $0.0331 | 110/124 (89%), $0.0346 |

## Cases that differ

| case | A | B | A did | B did |
|---|---|---|---|---|
| bed | 2/2 | 0/2 | walk / walk | walk / walk |
| go-and-wait | 2/2 | 0/2 | walk / walk | walk / walk |
| go-then-ask | 2/2 | 0/2 | walk / walk | walk / walk |
| go-then-report | 2/2 | 0/2 | walk / walk | walk / walk |
| go-yard-wait | 2/2 | 0/2 | walk / walk | walk / walk |
| take-give | 2/2 | 0/2 | walk / walk | walk / walk |
