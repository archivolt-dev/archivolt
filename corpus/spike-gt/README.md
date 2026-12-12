# Spike S2 mini ground truth

A small, hand-checked set of expected facts on which spike S2 compares parsing candidates. It is separate from the full
ground truth of the evaluation (`corpus/gt/`), which uses its own format.

## Scope

Only the facts of the three S2 rules:

- **R1 endpoints**: `EndpointDeclaration`, plus the `ComponentDeclaration` of each controller;
- **R2 injection points**: `InjectionPoint`, plus the `ComponentDeclaration` of each Spring component, configuration
  class and `@Bean` method;
- **R3 entity to table**: `EntityDeclaration` with its fields, and the `RepositoryDeclaration` that manages it.

Sources:

| File | Repository id | Source |
|---|---|---|
| `c1-petclinic.json` | `spring-petclinic` | C1 at the commit pinned in `../manifest.yaml` |
| `c3-petclinic-kotlin.json` | `spring-petclinic-kotlin` | C3 at the commit pinned in `../manifest.yaml` |
| `edge-cases.json` | `spike-edge-cases` | every case in `../spike-edge-cases/CASES.md` |

C1 and C3 are covered completely for R1–R3: every controller, component, configuration class, `@Bean` method,
repository and entity under `src/main`. A candidate runs on the whole project, so a partial subset would turn correct
facts into false positives. The one exception is the application class annotated with `@SpringBootApplication`: it is
out of scope, and candidate facts about it are dropped before matching.

Known gaps of the IR, recorded and not expected from candidates: parameters of `@Bean` methods (Spring injects them,
but `InjectionVia` has no value for them) and bean names given in a stereotype (`@Component("laserPrinter")`).

## Conventions

Facts are a JSON array in the IR format (`FactJson` in `archivolt-core`). Field values follow the IR documentation:

- `path` is the full path as written, class-level prefix included; no leading slash is added;
- a mapping with several paths gives one endpoint per path;
- `tableName` and `columnName` are set only when the source names them explicitly (`@Table(name)`, `@Column(name)`,
  `@JoinColumn(name)`); `null` is the marker for "not written in the source, derived from the class or field name by the
  naming strategy". The derived name (`DockSlot` → `dock_slot`) is not part of these facts: it depends on the naming
  strategy configured in the application and is resolved later, against the schema;
- `fields` of an entity list every persistent field, including those inherited from `@MappedSuperclass` classes, in
  declaration order from the top of the hierarchy; `@Transient` fields and Kotlin properties without a backing field
  (custom `get()`) are left out, so in Kotlin the private backing collection (`_pets`) is recorded, not the exposed
  property (`pets`);
- a Kotlin property with an explicit backing field (`field = …`) is recorded under the property name, with the type of
  the field;
- a Kotlin type that is inferred (`var firstName = ""`) is written as the inferred type (`String`);
- `qualifiedName` of a type reference is filled when the source makes it certain (same package or explicit import;
  `java.lang` and Kotlin built-in types are left without it);
- `provenance.file` is relative to the root of the source repository (for edge cases: relative to
  `corpus/spike-edge-cases/`);
- `provenance.line` is the line of the declaring keyword, not of its annotations: `class` for components and entities,
  the method for endpoints and `@Bean` methods, the field for field injection, the setter for setter injection, the
  parameter for constructor injection (one line for every parameter when the constructor fits on one line) and the
  `final` field for Lombok `@RequiredArgsConstructor`;
- `provenance.adapter` is `manual`, `provenance.source` is `MANUAL`.

## Matching

Facts of a candidate and of the ground truth are compared as **sets** of keys, per rule, after normalisation:

- R1 endpoints: `(ownerQualifiedName, handler, httpMethod, path)`, with a leading `/` added to `path` when missing;
- R2 injections: `(ownerQualifiedName, typeReference.name, via, qualifier)`;
- R2 components: `(qualifiedName, kind)`;
- R3 entities: `(qualifiedName, tableName)`;
- R3 entity fields: `(entity qualifiedName, field name, columnName)`, one key per field;
- R3 repositories: `(qualifiedName, entityType.name)`.

`provenance.line`, `adapter`, `source` and `confidence` are not compared. The remaining fields (`annotations`,
`fieldName`, `methods`, field types and relations) are recorded for error analysis, not for the score.

## Freezing

The expected facts are written before any candidate runs. The commit that completes them is tagged
`spike-gt-frozen`; a later change is recorded together with its reason.
