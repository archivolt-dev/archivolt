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

Performance [all]: 54 files, median 344 ms, allocated 288,1 MB per run [376, 349, 328, 346, 350, 309, 268, 344, 280, 272]
Performance [java]: 30 files, median 23 ms, allocated 21,4 MB per run [27, 19, 23, 23, 26, 23, 23, 23, 23, 28]
Performance [kotlin]: 24 files, median 271 ms, allocated 266,6 MB per run [251, 252, 262, 289, 281, 306, 271, 310, 240, 254]
Peak heap (all files): 143 MB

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
