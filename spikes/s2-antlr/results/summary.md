# antlr

Mean F1 (3 rules x 2 languages): 1,000

| Rule / language | TP | FP | FN | P | R | F1 |
|---|---|---|---|---|---|---|
| R1_ENDPOINTS/java | 26 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R1_ENDPOINTS/kotlin | 18 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/java | 36 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/kotlin | 23 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/java | 46 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/kotlin | 45 | 0 | 0 | 1,000 | 1,000 | 1,000 |

Performance: 54 files, median 296 ms per run ([296, 276, 268, 341, 331, 280, 359, 266, 321, 273]), peak heap 151 MB

## spring-petclinic
False negatives:
False positives:

## spring-petclinic-kotlin
False negatives:
False positives:

## spike-edge-cases
False negatives:
False positives:

## Robustness (recall on the original case)
Mean: 0,667; by language: java 0,875, kotlin 0,250
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,500
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 0,500
- kotlin/E14_stray-token.kt: 0,000
