# treesitter

Mean F1 (3 rules x 2 languages): 0,994

| Rule / language | TP | FP | FN | P | R | F1 |
|---|---|---|---|---|---|---|
| R1_ENDPOINTS/java | 26 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R1_ENDPOINTS/kotlin | 18 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/java | 36 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/kotlin | 23 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/java | 46 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/kotlin | 42 | 0 | 3 | 1,000 | 0,933 | 0,966 |

Performance [all]: 54 files, median 55 ms, allocated 13,6 MB per run [81, 72, 57, 64, 51, 48, 55, 38, 45, 43]
Performance [java]: 30 files, median 32 ms, allocated 6,9 MB per run [36, 40, 47, 41, 32, 29, 29, 29, 26, 25]
Performance [kotlin]: 24 files, median 19 ms, allocated 7,5 MB per run [20, 15, 17, 19, 19, 19, 19, 17, 18, 18]
Peak heap (all files): 62 MB

## spring-petclinic
False negatives:
False positives:

## spring-petclinic-kotlin
False negatives:
False positives:

## spike-edge-cases
False negatives:
- ENTITY(edgecases.e15.Crew, crews)
- ENTITY_FIELD(edgecases.e15.Crew, id, null)
- ENTITY_FIELD(edgecases.e15.Crew, members, null)
False positives:

## Robustness (recall on the original case)
Mean: 0,875; by language: java 0,875, kotlin 0,875
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,500
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 1,000
- kotlin/E14_stray-token.kt: 0,750
