# treesitter-main

Mean F1 (3 rules x 2 languages): 1,000

| Rule / language | TP | FP | FN | P | R | F1 |
|---|---|---|---|---|---|---|
| R1_ENDPOINTS/java | 26 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R1_ENDPOINTS/kotlin | 18 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/java | 36 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/kotlin | 23 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/java | 46 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/kotlin | 45 | 0 | 0 | 1,000 | 1,000 | 1,000 |

Performance [all]: 54 files, median 36 ms, allocated 14,0 MB per run [32, 88, 44, 48, 47, 33, 33, 30, 36, 29]
Performance [java]: 30 files, median 16 ms, allocated 6,3 MB per run [20, 16, 16, 17, 17, 31, 16, 13, 13, 13]
Performance [kotlin]: 24 files, median 17 ms, allocated 7,7 MB per run [17, 16, 18, 17, 17, 15, 14, 14, 16, 18]
Peak heap (all files): 129 MB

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
Mean: 0,917; by language: java 0,875, kotlin 1,000
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,500
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 1,000
- kotlin/E14_stray-token.kt: 1,000
