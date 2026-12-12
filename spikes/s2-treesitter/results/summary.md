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

Performance: 54 files, median 45 ms per run ([81, 75, 82, 51, 45, 40, 44, 40, 35, 36]), peak heap 62 MB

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
Mean: 0,875
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,500
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 1,000
- kotlin/E14_stray-token.kt: 0,750
