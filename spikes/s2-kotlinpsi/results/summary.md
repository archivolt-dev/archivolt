# kotlinpsi

Mean F1 (3 rules x 2 languages): 1,000

| Rule / language | TP | FP | FN | P | R | F1 |
|---|---|---|---|---|---|---|
| R1_ENDPOINTS/java | 26 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R1_ENDPOINTS/kotlin | 18 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/java | 36 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/kotlin | 23 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/java | 46 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/kotlin | 45 | 0 | 0 | 1,000 | 1,000 | 1,000 |

Performance [all]: 54 files, median 58 ms, allocated 10,5 MB per run [80, 67, 65, 67, 57, 58, 58, 51, 49, 46]
Performance [java]: 30 files, median 28 ms, allocated 7,8 MB per run [36, 31, 28, 26, 26, 33, 21, 25, 30, 25]
Performance [kotlin]: 24 files, median 12 ms, allocated 2,5 MB per run [16, 12, 14, 11, 12, 12, 13, 12, 10, 10]
Peak heap (all files): 31 MB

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
Mean: 0,750; by language: java 0,875, kotlin 0,500
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,500
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 1,000
- kotlin/E14_stray-token.kt: 0,000
