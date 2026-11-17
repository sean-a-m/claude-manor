# Interpreter cases compared

- A: baseline-first-20261113-140554 {:approach :first, :git {:branch "interpreter-guidance", :commit "ebf7bde", :dirty? true}, :templates-digest "52a359ac3b93", :cases-digest "15f846bbd41c"}
- B: first-final-20261113-160334 {:approach :first, :git {:branch "interpreter-first", :commit "21ed69f", :dirty? true}, :templates-digest "45cac7ca358b", :cases-digest "88cf7c1c39eb"}

**The cases files differ**: compare the counts with care.

| kind | A | B |
|---|---|---|
| absent-person | 6/6 (100%) | 6/6 (100%) |
| colour | 10/10 (100%) | 10/10 (100%) |
| free-then-final | 10/10 (100%) | 10/10 (100%) |
| go-then-act | 10/10 (100%) | 12/12 (100%) |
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
| walk | 4/4 (100%) | 3/4 (75%) |
| **total** | 122/124 (98%), $0.0331 | 123/126 (98%), $0.0359 |

## Cases that differ

| case | A | B | A did | B did |
|---|---|---|---|---|
| go-first-said-last |  | 2/2 |  | walk / walk |
| walk-into-pantry | 2/2 | 1/2 | walk / walk | walk / converse |
