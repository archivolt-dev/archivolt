# PetClinic reference projects: inventory and traps

Inventory of the three PetClinic projects used as the reference corpus (C1–C3), written before any parser
exists. It says what the graph should contain for each project and which constructs are likely to break
static extraction. Commits are pinned in [`manifest.yaml`](manifest.yaml); everything below refers to those
commits. All three projects are Apache-2.0 and run on Spring Boot 4.2.0.

Paths are relative to `src/main/java/org/springframework/samples/petclinic/` (C1, C2) or
`src/main/kotlin/org/springframework/samples/petclinic/` (C3).

| | C1 spring-petclinic | C2 spring-petclinic-rest | C3 spring-petclinic-kotlin |
|---|---|---|---|
| Commit | `1a87d29` (2026-12-03) | `476026a` (2026-12-02) | `3ff038c` (2026-11-30) |
| Style | Spring MVC + Thymeleaf views | REST API, OpenAPI-first | Spring MVC + Thymeleaf views |
| Main source files | 30 `.java` | 88 `.java` | 24 `.kt` |
| Controllers | 6 `@Controller` | 10 `@RestController` + 1 `@ControllerAdvice` | 6 `@Controller` |
| Endpoints | 17 | 37 (+1 declared, not implemented) | 18 |
| Service layer | none | `ClinicService`, `UserService` | none |
| Spring Data repositories | 3 | 7 (+ 7 JPA and 7 JDBC alternatives) | 4 |
| Entities | 6 | 8 | 6 |
| Tables | 7 | 9 | 7 |
| Schema dialects | h2, mysql, postgres | h2, hsqldb, mysql, postgres | h2, mysql |

## C1 spring-petclinic

**Controllers and endpoints.** No class-level prefix except `PetController`. Handlers return view names
(`String`) or `ModelAndView`, except `VetController.showResourcesVetList` (`@ResponseBody`).

| Controller | Method | Path | Handler | Injected |
|---|---|---|---|---|
| `owner.OwnerController` | GET | `/owners/new` | `initCreationForm` | `OwnerRepository` |
| | POST | `/owners/new` | `processCreationForm` | |
| | GET | `/owners/find` | `initFindForm` | |
| | GET | `/owners` | `processFindForm` | |
| | GET | `/owners/{ownerId}/edit` | `initUpdateOwnerForm` | |
| | POST | `/owners/{ownerId}/edit` | `processUpdateOwnerForm` | |
| | GET | `/owners/{ownerId}` | `showOwner` | |
| `owner.PetController` (`@RequestMapping("/owners/{ownerId}")`) | GET | `/owners/{ownerId}/pets/new` | `initCreationForm` | `OwnerRepository`, `PetTypeRepository` |
| | POST | `/owners/{ownerId}/pets/new` | `processCreationForm` | |
| | GET | `/owners/{ownerId}/pets/{petId}/edit` | `initUpdateForm` | |
| | POST | `/owners/{ownerId}/pets/{petId}/edit` | `processUpdateForm` | |
| `owner.VisitController` | GET | `/owners/{ownerId}/pets/{petId}/visits/new` | `initNewVisitForm` | `OwnerRepository` |
| | POST | `/owners/{ownerId}/pets/{petId}/visits/new` | `processNewVisitForm` | |
| `vet.VetController` | GET | `/vets.html` | `showVetList` | `VetRepository` |
| | GET | `/vets` | `showResourcesVetList` | |
| `system.CrashController` | GET | `/oups` | `triggerException` | — |
| `system.WelcomeController` | GET | `/` | `welcome` | — |

All injection is through a single constructor without `@Autowired`.

**Other components.** `owner.PetTypeFormatter` (`@Component`, injects `PetTypeRepository`),
`system.CacheConfiguration` (`@Configuration`, `@Bean petclinicCacheConfigurationCustomizer`),
`system.WebConfiguration` (`@Configuration`, `@Bean localeResolver`). `owner.PetValidator` is not a bean; the
controller creates it in `@InitBinder`.

**Repositories.**

| Repository | Extends | Entity | Declared methods |
|---|---|---|---|
| `owner.OwnerRepository` | `JpaRepository<Owner, Integer>` | `Owner` | `findByLastNameStartingWith` (derived, pageable), `findById` (redeclared) |
| `owner.PetTypeRepository` | `JpaRepository<PetType, Integer>` | `PetType` | `findPetTypes` (`@Query` JPQL) |
| `vet.VetRepository` | `Repository<Vet, Integer>` | `Vet` | `findAll()`, `findAll(Pageable)`, both `@Cacheable("vets")` |

**Entities and tables.** `model.BaseEntity` (`@Id id`), `model.NamedEntity` (`name`) and `model.Person`
(`firstName`, `lastName`) are `@MappedSuperclass`.

| Entity | Table | Columns from mapping | Relations |
|---|---|---|---|
| `owner.Owner` (Person) | `owners` | `address`, `city`, `telephone` + `first_name`, `last_name` | `@OneToMany pets` via `@JoinColumn(name = "owner_id")` (unidirectional) |
| `owner.Pet` (NamedEntity) | `pets` | `birth_date`, `name` | `@ManyToOne type` → `type_id`; `@OneToMany visits` via `pet_id` |
| `owner.PetType` (NamedEntity) | `types` | `name` | — |
| `owner.Visit` (BaseEntity) | `visits` | `visit_date` (`@Column(name)`), `description` (no `@Column`) | — |
| `vet.Vet` (Person) | `vets` | `first_name`, `last_name` | `@ManyToMany specialties` via `@JoinTable vet_specialties(vet_id, specialty_id)` |
| `vet.Specialty` (NamedEntity) | `specialties` | `name` | — |

Schema in `src/main/resources/db/{h2,mysql,postgres}/schema.sql`, selected by `database=…`
(`spring.sql.init.schema-locations=classpath*:db/${database}/schema.sql`); `ddl-auto=none`. Tables: `vets`,
`specialties`, `vet_specialties`, `types`, `owners`, `pets`, `visits`. Column names follow the implicit
snake_case naming strategy (`firstName` → `first_name`, `birthDate` → `birth_date`), mostly without an
explicit `@Column(name)`.

## C2 spring-petclinic-rest

**Controllers and endpoints.** Every controller except `RootRestControllerV1` implements an interface
generated by `openapi-generator-maven-plugin` (`generatorName=spring`, `interfaceOnly=true`,
`apiPackage=org.springframework.samples.petclinic.rest.api`) from `src/main/resources/openapi.yml`. The
generated interfaces carry `@RequestMapping`/`@GetMapping`; the controllers only add a class-level
`@RequestMapping("/api")` or `("api")` and `@Override` the operations. The effective path is
`server.servlet.context-path` (`/petclinic/`) + `/api` + spec path, e.g. `/petclinic/api/owners/{ownerId}`.

| Controller (`rest.controller.…`) | Implements | Operations (spec path, method) |
|---|---|---|
| `v1.OwnerRestControllerV1` | `OwnersApi` | `listOwners` GET `/owners`, `addOwner` POST `/owners`, `getOwner` GET, `updateOwner` PUT, `deleteOwner` DELETE `/owners/{ownerId}`, `addPetToOwner` POST `/owners/{ownerId}/pets`, `getOwnersPet` GET, `updateOwnersPet` PUT `/owners/{ownerId}/pets/{petId}`, `addVisitToOwner` POST `/owners/{ownerId}/pets/{petId}/visits` |
| `v1.PetRestControllerV1` | `PetsApi` | `listPets` GET `/pets`; `getPet` GET, `updatePet` PUT, `deletePet` DELETE `/pets/{petId}` |
| `v1.PetTypeRestControllerV1` | `PettypesApi` | `listPetTypes` GET, `addPetType` POST `/pettypes`; `getPetType` GET, `updatePetType` PUT, `deletePetType` DELETE `/pettypes/{petTypeId}` |
| `v1.SpecialtyRestControllerV1` | `SpecialtiesApi` | `listSpecialties` GET, `addSpecialty` POST `/specialties`; get/update/delete `/specialties/{specialtyId}` |
| `v1.VetRestControllerV1` | `VetsApi` | `listVets` GET, `addVet` POST `/vets`; get/update/delete `/vets/{vetId}` |
| `v1.VisitRestControllerV1` | `VisitsApi` | `listVisits` GET, `addVisit` POST `/visits`; get/update/delete `/visits/{visitId}` |
| `v1.UserRestControllerV1` | `UsersApi` | `addUser` POST `/users` |
| `v2.OwnerRestControllerV2` | `OwnerV2Api` | `listOwnersPage` GET `/v2/owners` |
| `v2.PetRestControllerV2` | `PetV2Api` | `listPetsPage` GET `/v2/pets` |
| `v1.RootRestControllerV1` | — | `@RequestMapping("/")` on class and method, no HTTP method (matches all) |

That is 36 implemented operations plus the root mapping. `openapi.yml` also declares `GET /oops`
(`failingRequest`, tag `oops`), which no controller implements. Every operation has `@PreAuthorize` with a
role from the `Roles` bean (`hasRole(@roles.OWNER_ADMIN)`), but it only takes effect when
`petclinic.security.enable=true`. `rest.advice.ExceptionControllerAdvice` is `@ControllerAdvice`.

Controllers inject `ClinicService` (8 of 10), `UserService` and MapStruct mappers through the constructor.

**Services.** `service.ClinicServiceImpl` (`@Service`, implements `ClinicService`) injects six repository
interfaces through its constructor: `PetRepository`, `VetRepository`, `OwnerRepository`, `VisitRepository`,
`SpecialtyRepository`, `PetTypeRepository`. `service.UserServiceImpl` (`@Service`) uses **field injection**
(`@Autowired private UserRepository userRepository`).

**Repositories.** Three implementations of every repository, chosen by Spring profile. The default is
`spring.profiles.active=h2,spring-data-jpa`.

- `repository.*Repository`: seven plain interfaces (`OwnerRepository`, `PetRepository`, `PetTypeRepository`,
  `SpecialtyRepository`, `UserRepository`, `VetRepository`, `VisitRepository`) with no Spring annotation and
  no Spring Data supertype. They declare the methods, including derived-query names such as
  `findByLastName`, `findByName`, `findSpecialtiesByNameIn`, `findByPetId`.
- `repository.springdatajpa.SpringData*Repository` (`@Profile("spring-data-jpa")`): each extends the plain
  interface **and** `Repository<Entity, Id>` (`Repository<User, String>` for users), so the Spring Data
  repository inherits most methods from a non-Spring interface. `SpringDataOwnerRepository` overrides four
  methods with `@Query` JPQL (`… LIKE :lastName%`, `left join fetch`); `SpringDataPetRepository` adds two.
  Pet, PetType, Specialty and Visit also get a custom fragment: `*RepositoryOverride` interface plus
  `SpringData*RepositoryImpl` class with `@PersistenceContext EntityManager`.
- `repository.jpa.Jpa*RepositoryImpl` (`@Profile("jpa")`): hand-written `EntityManager` implementations.
- `repository.jdbc.Jdbc*RepositoryImpl` (`@Profile("jdbc")`): `JdbcTemplate` with SQL strings, row mappers
  and a `JdbcPet` subclass of `Pet`.

**Entities and tables.** Same `@MappedSuperclass` hierarchy as C1, but every column has an explicit
`@Column(name)`.

| Entity (`model.…`) | Table | Notes |
|---|---|---|
| `Owner` | `owners` | `@OneToMany(mappedBy = "owner") pets` (bidirectional, unlike C1) |
| `Pet` | `pets` | `@ManyToOne(cascade = ALL) type` → `type_id`, `@ManyToOne owner` → `owner_id`, `@OneToMany(mappedBy = "pet") visits` |
| `PetType` | `types` | |
| `Visit` | `visits` | `@ManyToOne pet` → `pet_id` |
| `Vet` | `vets` | `@ManyToMany` + `@JoinTable vet_specialties` |
| `Specialty` | `specialties` | |
| `User` | `users` | `@Id username` (String), `@OneToMany(mappedBy = "user") roles` |
| `Role` | `roles` | `@ManyToOne user` → `username`, `@UniqueConstraint(username, role)` |

Schema in `src/main/resources/db/{h2,hsqldb,mysql,postgres}/schema.sql`, selected by
`spring.sql.init.platform`. Tables: `vets`, `specialties`, `vet_specialties`, `types`, `owners`, `pets`,
`visits`, `users`, `roles`.

## C3 spring-petclinic-kotlin

Same screens as C1, ported to Kotlin with `kotlin("plugin.spring")`, `kotlin("plugin.jpa")` and an `allOpen` block for
`@Entity`/`@MappedSuperclass`/`@Embeddable` (Spring beans and entities are opened, entities get no-arg
constructors at compile time). All injection is through the primary constructor.

**Controllers and endpoints.**

| Controller | Method | Path | Handler | Injected |
|---|---|---|---|---|
| `owner.OwnerController` | GET/POST | `/owners/new` | `initCreationForm` / `processCreationForm` | `OwnerRepository`, `VisitRepository` |
| | GET | `/owners/find` | `initFindForm` | |
| | GET | `/owners` | `processFindForm` | |
| | GET/POST | `/owners/{ownerId}/edit` | `initUpdateOwnerForm` / `processUpdateOwnerForm` | |
| | GET | `/owners/{ownerId}` | `showOwner` | |
| `owner.PetController` (`@RequestMapping("/owners/{ownerId}")`) | GET/POST | `/owners/{ownerId}/pets/new` | `initCreationForm` / `processCreationForm` | `PetRepository`, `OwnerRepository` |
| | GET/POST | `/owners/{ownerId}/pets/{petId}/edit` | `initUpdateForm` / `processUpdateForm` | |
| `owner.VisitController` | GET | `/owners/*/pets/{petId}/visits/new` | `initNewVisitForm` | `VisitRepository`, `PetRepository` |
| | POST | `/owners/{ownerId}/pets/{petId}/visits/new` | `processNewVisitForm` | |
| `vet.VetController` | GET | `/vets.html` | `showHtmlVetList` | `VetRepository` |
| | GET | `vets.json` (no leading `/`, `produces = ["application/json"]`) | `showJsonVetList` | |
| | GET | `vets.xml` | `showXmlVetList` | |
| `system.CrashController` | GET | `/oups` | `triggerException` | — |
| `system.WelcomeController` | GET | `/` | `welcome` | — |

**Other components.** `owner.PetTypeFormatter` (`@Component`, injects `PetRepository`), `system.CacheConfig`
(`@Bean cacheManagerCustomizer`). No `WebConfiguration` (C1 has one).

**Repositories.** All extend `Repository<…, Int>` and declare every method they use.

| Repository | Entity | Methods |
|---|---|---|
| `owner.OwnerRepository` | `Owner` | `findByLastName` and `findById` (`@Query` JPQL with `left join fetch owner._pets`), `save` |
| `owner.PetRepository` | `Pet` | `findPetTypes` (`@Query` on **PetType**), `findById`, `save` |
| `vet.VetRepository` | `Vet` | `findAll` (`@Cacheable("vets")`) |
| `visit.VisitRepository` | `Visit` | `save`, `findByPetId` (derived) |

There is no `PetTypeRepository`; pet types are read through `PetRepository`.

**Entities and tables.** `@MappedSuperclass` hierarchy as in C1, with explicit `@Column(name)` everywhere.

| Entity | Table | Relations |
|---|---|---|
| `owner.Owner` | `owners` | `@OneToMany(mappedBy = "owner") private val _pets: MutableSet<Pet>`, exposed as computed `val pets: List<Pet>` |
| `owner.Pet` | `pets` | `@ManyToOne type` → `type_id`, `@ManyToOne owner` → `owner_id`; `_visits` is `@Transient` |
| `owner.PetType` | `types` | |
| `visit.Visit` (package `visit`, not `owner`) | `visits` | **no relation**: plain `@Column(name = "pet_id") var petId: Int?` |
| `vet.Vet` | `vets` | `@ManyToMany` + `@JoinTable vet_specialties` on `private val _specialties` |
| `vet.Specialty` | `specialties` | |

Schema in `src/main/resources/db/{h2,mysql}/schema.sql`. Same seven tables as C1; the H2 schema differs from
C1's (`pets.name` is `VARCHAR` not `VARCHAR_IGNORECASE`, `owner_id` and `pet_id` are `NOT NULL`, no
`unique_owner_pet_name` constraint).

## Traps

Constructs that a static extractor can get wrong, with the project where they occur. "Graph impact" says
what goes wrong if the construct is ignored.

| # | Trap | Where | Graph impact |
|---|---|---|---|
| T1 | Endpoint mappings live in **generated code**: controllers implement OpenAPI-generated interfaces, the source has only `@Override` methods | C2, all controllers but root | No endpoints at all for C2 if only `src/` is parsed. Options: read `openapi.yml`, parse `target/generated-sources`, or follow `implements` into generated interfaces |
| T2 | Effective path is assembled from three places: `server.servlet.context-path`, class `@RequestMapping` (`"/api"` vs `"api"`), method mapping from the spec | C2 | Wrong or unmatched paths; `api` without a leading slash must normalise to `/api` |
| T3 | Operation declared in the spec but not implemented (`GET /oops`) | C2 | An endpoint that exists in the contract and is not served. Not an `EndpointDeclaration` from code; a candidate for a dead-code or contract check |
| T4 | Three implementations of each repository interface, selected by `@Profile` (`jdbc`, `jpa`, `spring-data-jpa`) | C2 | Injection of `OwnerRepository` resolves to 3 candidates. The resolver needs the active profile (`spring.profiles.active` in properties) or must record all candidates with lower confidence |
| T5 | Spring Data repository inherits methods from a **plain interface** (`SpringDataOwnerRepository extends OwnerRepository, Repository<Owner, Integer>`); derived-query names are declared on the non-Spring interface | C2 | Services inject the plain interface, so endpoint → repository edges point at a type that is not a Spring Data repository. Derived queries (`findByName`, `findSpecialtiesByNameIn`) are missed if only the Spring Data interface is read |
| T6 | Custom repository fragments: `*RepositoryOverride` + `SpringData*RepositoryImpl` with `EntityManager` | C2 | Extra components that look like repositories; `delete` is implemented by hand, not by Spring Data |
| T7 | JDBC repositories with SQL in strings and row mappers | C2 (`jdbc` profile) | Table access invisible to JPA rules; out of MVP scope, but the classes are in the source tree and must not create false entities |
| T8 | Field injection with `@Autowired` | C2 `UserServiceImpl` | Missed injection if only constructors are read |
| T9 | Beans generated by annotation processors: MapStruct mappers (`@Mapper`, `defaultComponentModel=spring`) | C2 | Controllers inject `OwnerMapper` etc., whose implementation exists only after compilation. Injection target has no source declaration |
| T10 | Conditional configuration: `@ConditionalOnProperty(petclinic.security.enable)` on two alternative security configs | C2 | Both configs and their `@Bean`s appear; only one is active |
| T11 | `@RequestMapping` without an HTTP method | C2 `RootRestControllerV1` | Endpoint matches every method; `httpMethod` needs a value for "any" or one fact per method |
| T12 | No service layer: controllers call repositories directly | C1, C3 | Endpoint → repository edges without a service in between; queries expecting endpoint → service → repository miss them |
| T13 | `@ModelAttribute` methods run before every handler and call repositories (`findOwner`, `populatePetTypes`) | C1, C3 | Repository usage that belongs to all handlers in the controller, not to one handler body |
| T14 | Class-level prefix with a path variable (`@RequestMapping("/owners/{ownerId}")`) | C1, C3 `PetController` | Wrong paths if the prefix is dropped |
| T15 | Paths without a leading slash (`"vets.json"`, `"vets.xml"`) and wildcard segments (`/owners/*/pets/{petId}/visits/new`) | C3 | Path normalisation; GET and POST of the same screen differ in `*` vs `{ownerId}` |
| T16 | Repository whose `@Query` targets a different entity than its type argument (`PetRepository.findPetTypes` selects `PetType`) | C3 `PetRepository` | Repository → entity edge from the type argument (`Pet`) misses the `PetType` read |
| T17 | Repository extending bare `Repository<T, ID>` and redeclaring CRUD methods; `JpaRepository` with redeclared `findById` | C1 `VetRepository`, `OwnerRepository`; all of C3 | Inherited CRUD methods are not in the source; only declared methods are visible |
| T18 | Kotlin backing-field pattern: `@OneToMany private val _pets` + computed `val pets`; JPQL refers to `owner._pets` | C3 | Relation is on a private field with a leading underscore; the public property has no annotation |
| T19 | Relation not modelled in JPA: `Visit.petId` is a plain column, `Pet._visits` is `@Transient` | C3 | No entity → entity edge Pet–Visit in C3 although the table has `visits.pet_id`; the schema FK and the entity model disagree (a real finding, not an error) |
| T20 | Implicit column names (no `@Column(name)`): `firstName` → `first_name`, `Visit.description` without `@Column` | C1 | Resolver must apply Spring's snake_case naming strategy to match columns |
| T21 | Unidirectional `@OneToMany` with `@JoinColumn` (FK column on the child table, declared on the parent) | C1 `Owner.pets`, `Pet.visits` | Column `owner_id` belongs to `pets`, not to `owners` |
| T22 | `@JoinTable` with nested `@JoinColumn` annotations | all | Join table `vet_specialties` has no entity; its columns come only from the annotation |
| T23 | `@MappedSuperclass` chain (`BaseEntity` → `Person` → `Owner`) | all | Inherited columns (`id`, `first_name`, `last_name`) must be attributed to every subclass table |
| T24 | Schema differs per dialect and is chosen at runtime (`db/${database}/schema.sql`, `spring.sql.init.platform`) | all | Which file is "the" schema? The H2 file is the default in all three |
| T25 | DDL styles: FKs via `ALTER TABLE … ADD CONSTRAINT` (H2, HSQLDB) vs inline `REFERENCES` (Postgres) vs `FOREIGN KEY` clause (MySQL); `CREATE TABLE IF NOT EXISTS`; `CREATE  TABLE` with two spaces (C2 HSQLDB); dialect types (`VARCHAR_IGNORECASE`, `GENERATED BY DEFAULT AS IDENTITY`) | all | Regex-based schema extraction misses FKs or tables |
| T26 | Hibernate may alter the schema: `ddl-auto=update` in C2's `application-h2.properties` (C1 and C3 use `none`) | C2 | DDL files are not the full truth for the H2 profile |
| T27 | Same class names across packages and projects (`OwnerRepository` is a Spring Data repository in C1/C3, a plain interface in C2) | all | Keys must use qualified names; ground truth per project |
| T28 | Spring AOP aspect matching repositories (`@Around("within(@org.springframework.stereotype.Repository *)")`) | C2 `CallMonitoringAspect` | Not a component edge; must not be read as a dependency |

## What this means for later tasks

| Task | Takeaway |
|---|---|
| AL-012 mini ground truth | C1 and C3 cover T12–T23 with small files; C2 is the only source of T1–T11 (profiles, generated interfaces, field injection). Edge cases to copy into `corpus/spike-edge-cases/`: T4, T5, T8, T14, T15, T18, T19, T20, T21 |
| AL-024 ground-truth format | Path normalisation (T2, T15), "any method" endpoints (T11), and whether a profile-dependent edge (T4) counts as one edge or several must be decided in the format, before matching |
| Parser spike S2 | T1 and T9 need generated sources or a non-Java input (`openapi.yml`); a syntax-only backend cannot see them. Decide whether C2 is indexed with generated sources |
| Schema extraction | T24–T26: pick the H2 schema per project as the default and record the dialect in provenance |
