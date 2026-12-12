# S2 robustness set

Broken copies of edge cases, identical for every candidate. Each file is named `<case>_<damage>`; the expected facts
are those of the original case in `corpus/spike-gt/edge-cases.json`, and the score is the recall on them.

| File | Damage |
|---|---|
| `java/E06_unclosed-method.java` | closing brace of `showShipment` removed |
| `java/E06_broken-statement.java` | `int broken = ;` inside `listShipments` |
| `java/E03_no-imports.java` | all imports removed (nothing resolves against Spring) |
| `java/E08_no-imports.java` | all imports removed (nothing resolves against Jakarta Persistence) |
| `kotlin/E11_unclosed-call.kt` | `nextFreeSlot(` left unclosed |
| `kotlin/E14_stray-token.kt` | `???` between the annotations and the class |
