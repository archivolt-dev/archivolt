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

Performance [all]: 54 files, median 50 ms, allocated 14,5 MB per run [68, 58, 57, 50, 43, 39, 51, 50, 44, 43]
Performance [java]: 30 files, median 24 ms, allocated 6,4 MB per run [22, 30, 23, 25, 24, 24, 27, 27, 22, 20]
Performance [kotlin]: 24 files, median 25 ms, allocated 7,6 MB per run [25, 19, 21, 32, 47, 23, 25, 24, 24, 41]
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
