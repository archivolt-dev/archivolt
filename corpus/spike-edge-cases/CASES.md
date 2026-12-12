# Spike edge cases

Small source files, one phenomenon each, used together with the PetClinic subset to measure parsing candidates in spike S2
(see `../spike-gt/README.md`). The files are never compiled: S2 analyses source without building it, so missing
dependencies (Spring, Lombok, Jakarta Persistence) are intentional. Several top-level types share one file, so none of
them is `public`.

Rules refer to the three S2 rules: **R1** endpoints, **R2** injection points, **R3** entity to table.

| ID | File | Rule | What it tests | Expected in words |
|---|---|---|---|---|
| E01 | `java/E01_FieldInjection.java` | R2 | injection through an `@Autowired` field | one `FIELD` injection of `InvoiceStore` into `InvoiceArchiver`, field `invoiceStore`; the plain `int` field is not injected |
| E02 | `java/E02_SetterInjection.java` | R2 | injection through an `@Autowired` setter | one `SETTER` injection of `RateTable`; `setCurrency` without `@Autowired` is not an injection point |
| E03 | `java/E03_QualifierTwoImplementations.java` | R2 | `@Qualifier` choosing between two implementations | one `CONSTRUCTOR` injection of `LabelPrinter` into `ParcelLabelService` with qualifier `thermalPrinter`; both printers are `COMPONENT`s (their bean names are not part of the IR) |
| E04 | `java/E04_LombokRequiredArgsConstructor.java` | R2 | Lombok `@RequiredArgsConstructor` (no constructor in source) | two `CONSTRUCTOR` injections, one per `final` instance field; the non-final and the static field are not injected |
| E05 | `java/E05_BeanInConfiguration.java` | R2 | `@Bean` methods in a `@Configuration` class | one `CONFIGURATION` component and two `BEAN` components (`Clock`, `StockLevelPolicy`); the private helper is not a bean; the `Clock` parameter of `stockLevelPolicy` is a real injection that the IR cannot express, so it is not expected |
| E06 | `java/E06_ClassLevelRequestMapping.java` | R1 | class-level `@RequestMapping` prefix, `@RequestMapping` with `method` | five endpoints under `/api/shipments` (GET, GET, POST, PUT, DELETE); the public method without a mapping is not an endpoint |
| E07 | `java/E07_TableName.java` | R3 | explicit `@Table(name)` next to the default table name | `CargoManifest` with table `cargo_manifests`; `DockSlot` with no explicit table name (naming convention applies) |
| E08 | `java/E08_ColumnName.java` | R3 | `@Column(name)`, a field without `@Column`, a `@Transient` field | entity `Container` (table `containers`) with columns `container_id`, `iso_code` and the unnamed `inspectedOn`; `selectedInUi` is not persistent |
| E09 | `java/E09_MappedSuperclass.java` | R3 | fields inherited from a `@MappedSuperclass` | one entity `BerthBooking` (table `berth_bookings`) whose fields include the inherited `id` and `createdAt` (column `created_at`); `AuditedRecord` is not an entity |
| E10 | `kotlin/E10_PrimaryConstructor.kt` | R2 | Kotlin primary constructor, including a parameter that is not a property | three `CONSTRUCTOR` injections (`VehicleRegistry`, `WorkshopScheduler`, `AlertSink`) |
| E11 | `kotlin/E11_LateinitAutowired.kt` | R2 | Kotlin `lateinit var` with `@Autowired` | one `FIELD` injection of `ShiftCalendar`; the other `lateinit var` is not injected |
| E12 | `java/E12_MultipleConstructors.java` | R2 | two constructors with different parameters, one marked `@Autowired` | two `CONSTRUCTOR` injections (`DistanceMatrix`, `TrafficFeed`) from the `@Autowired` constructor; `LegacyRouteMap` from the other constructor is not injected |
| E13 | `java/E13_PathVariants.java` | R1 | path without a leading slash, several paths on one method, `path =` attribute | four endpoints: `reports`, `/reports/daily`, `/reports/today` (same handler), `/reports/export` |
| E14 | `kotlin/E14_KotlinEntity.kt` | R3 | Kotlin entity with mapping annotations on primary constructor properties | entity `FuelCard` (table `fuel_cards`) with fields `id`, `number` (column `card_number`) and `monthlyLimit` |
| E15 | `kotlin/E15_ExplicitBackingField.kt` | R3 | Kotlin explicit backing field (`field = mutableListOf()`) on a mapped collection | entities `Crew` (table `crews`) with fields `id` and `members` (`OneToMany`, the backing field keeps the property name) and `CrewMember` (table `crew_members`) with `id`, `name` and `crew` (column `crew_id`) |
