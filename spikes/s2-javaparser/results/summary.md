# javaparser

Mean F1 (3 rules x 2 languages): 0,500

| Rule / language | TP | FP | FN | P | R | F1 |
|---|---|---|---|---|---|---|
| R1_ENDPOINTS/java | 26 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R1_ENDPOINTS/kotlin | 0 | 0 | 18 | 1,000 | 0,000 | 0,000 |
| R2_INJECTION/java | 36 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R2_INJECTION/kotlin | 0 | 0 | 23 | 1,000 | 0,000 | 0,000 |
| R3_ENTITY_TO_TABLE/java | 46 | 0 | 0 | 1,000 | 1,000 | 1,000 |
| R3_ENTITY_TO_TABLE/kotlin | 0 | 0 | 45 | 1,000 | 0,000 | 0,000 |

Performance [all]: 54 files, median 131 ms, allocated 25,2 MB per run [138, 122, 127, 134, 125, 131, 153, 137, 122, 128]
Performance [java]: 30 files, median 109 ms, allocated 24,7 MB per run [98, 91, 109, 93, 96, 116, 128, 113, 119, 107]
Performance [kotlin]: 24 files, median 0 ms, allocated 0,0 MB per run [0, 0, 0, 0, 0, 0, 0, 0, 0, 0]
Peak heap (all files): 113 MB

## spring-petclinic
False negatives:
False positives:

## spring-petclinic-kotlin
False negatives:
- COMPONENT(org.springframework.boot.cache.autoconfigure.JCacheManagerCustomizer, BEAN)
- COMPONENT(org.springframework.samples.petclinic.owner.OwnerController, CONTROLLER)
- COMPONENT(org.springframework.samples.petclinic.owner.PetController, CONTROLLER)
- COMPONENT(org.springframework.samples.petclinic.owner.PetTypeFormatter, COMPONENT)
- COMPONENT(org.springframework.samples.petclinic.owner.VisitController, CONTROLLER)
- COMPONENT(org.springframework.samples.petclinic.system.CacheConfig, CONFIGURATION)
- COMPONENT(org.springframework.samples.petclinic.system.CrashController, CONTROLLER)
- COMPONENT(org.springframework.samples.petclinic.system.WelcomeController, CONTROLLER)
- COMPONENT(org.springframework.samples.petclinic.vet.VetController, CONTROLLER)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, initCreationForm, GET, /owners/new)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, initFindForm, GET, /owners/find)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, initUpdateOwnerForm, GET, /owners/{ownerId}/edit)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, processCreationForm, POST, /owners/new)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, processFindForm, GET, /owners)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, processUpdateOwnerForm, POST, /owners/{ownerId}/edit)
- ENDPOINT(org.springframework.samples.petclinic.owner.OwnerController, showOwner, GET, /owners/{ownerId})
- ENDPOINT(org.springframework.samples.petclinic.owner.PetController, initCreationForm, GET, /owners/{ownerId}/pets/new)
- ENDPOINT(org.springframework.samples.petclinic.owner.PetController, initUpdateForm, GET, /owners/{ownerId}/pets/{petId}/edit)
- ENDPOINT(org.springframework.samples.petclinic.owner.PetController, processCreationForm, POST, /owners/{ownerId}/pets/new)
- ENDPOINT(org.springframework.samples.petclinic.owner.PetController, processUpdateForm, POST, /owners/{ownerId}/pets/{petId}/edit)
- ENDPOINT(org.springframework.samples.petclinic.owner.VisitController, initNewVisitForm, GET, /owners/*/pets/{petId}/visits/new)
- ENDPOINT(org.springframework.samples.petclinic.owner.VisitController, processNewVisitForm, POST, /owners/{ownerId}/pets/{petId}/visits/new)
- ENDPOINT(org.springframework.samples.petclinic.system.CrashController, triggerException, GET, /oups)
- ENDPOINT(org.springframework.samples.petclinic.system.WelcomeController, welcome, GET, /)
- ENDPOINT(org.springframework.samples.petclinic.vet.VetController, showHtmlVetList, GET, /vets.html)
- ENDPOINT(org.springframework.samples.petclinic.vet.VetController, showJsonVetList, GET, /vets.json)
- ENDPOINT(org.springframework.samples.petclinic.vet.VetController, showXmlVetList, GET, /vets.xml)
- ENTITY(org.springframework.samples.petclinic.owner.Owner, owners)
- ENTITY(org.springframework.samples.petclinic.owner.Pet, pets)
- ENTITY(org.springframework.samples.petclinic.owner.PetType, types)
- ENTITY(org.springframework.samples.petclinic.vet.Specialty, specialties)
- ENTITY(org.springframework.samples.petclinic.vet.Vet, vets)
- ENTITY(org.springframework.samples.petclinic.visit.Visit, visits)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, _pets, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, address, address)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, city, city)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, firstName, first_name)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, lastName, last_name)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Owner, telephone, telephone)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Pet, birthDate, birth_date)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Pet, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Pet, name, name)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Pet, owner, owner_id)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.Pet, type, type_id)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.PetType, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.owner.PetType, name, name)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Specialty, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Specialty, name, name)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Vet, _specialties, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Vet, firstName, first_name)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Vet, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.vet.Vet, lastName, last_name)
- ENTITY_FIELD(org.springframework.samples.petclinic.visit.Visit, date, visit_date)
- ENTITY_FIELD(org.springframework.samples.petclinic.visit.Visit, description, description)
- ENTITY_FIELD(org.springframework.samples.petclinic.visit.Visit, id, null)
- ENTITY_FIELD(org.springframework.samples.petclinic.visit.Visit, petId, pet_id)
- INJECTION(org.springframework.samples.petclinic.owner.OwnerController, OwnerRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.OwnerController, VisitRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.PetController, OwnerRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.PetController, PetRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.PetTypeFormatter, PetRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.VisitController, PetRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.owner.VisitController, VisitRepository, CONSTRUCTOR, null)
- INJECTION(org.springframework.samples.petclinic.vet.VetController, VetRepository, CONSTRUCTOR, null)
- REPOSITORY(org.springframework.samples.petclinic.owner.OwnerRepository, Owner)
- REPOSITORY(org.springframework.samples.petclinic.owner.PetRepository, Pet)
- REPOSITORY(org.springframework.samples.petclinic.vet.VetRepository, Vet)
- REPOSITORY(org.springframework.samples.petclinic.visit.VisitRepository, Visit)
False positives:

## spike-edge-cases
False negatives:
- COMPONENT(edgecases.e10.FleetMaintenanceService, SERVICE)
- COMPONENT(edgecases.e11.DriverShiftPlanner, COMPONENT)
- ENTITY(edgecases.e14.FuelCard, fuel_cards)
- ENTITY(edgecases.e15.Crew, crews)
- ENTITY(edgecases.e15.CrewMember, crew_members)
- ENTITY_FIELD(edgecases.e14.FuelCard, id, null)
- ENTITY_FIELD(edgecases.e14.FuelCard, monthlyLimit, null)
- ENTITY_FIELD(edgecases.e14.FuelCard, number, card_number)
- ENTITY_FIELD(edgecases.e15.Crew, id, null)
- ENTITY_FIELD(edgecases.e15.Crew, members, null)
- ENTITY_FIELD(edgecases.e15.CrewMember, crew, crew_id)
- ENTITY_FIELD(edgecases.e15.CrewMember, id, null)
- ENTITY_FIELD(edgecases.e15.CrewMember, name, null)
- INJECTION(edgecases.e10.FleetMaintenanceService, AlertSink, CONSTRUCTOR, null)
- INJECTION(edgecases.e10.FleetMaintenanceService, VehicleRegistry, CONSTRUCTOR, null)
- INJECTION(edgecases.e10.FleetMaintenanceService, WorkshopScheduler, CONSTRUCTOR, null)
- INJECTION(edgecases.e11.DriverShiftPlanner, ShiftCalendar, FIELD, null)
False positives:

## Robustness (recall on the original case)
Mean: 0,500; by language: java 0,750, kotlin 0,000
- java/E03_no-imports.java: 1,000
- java/E06_broken-statement.java: 1,000
- java/E06_unclosed-method.java: 0,000
- java/E08_no-imports.java: 1,000
- kotlin/E11_unclosed-call.kt: 0,000
- kotlin/E14_stray-token.kt: 0,000
