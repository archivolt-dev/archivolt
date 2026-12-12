// E07: an entity with an explicit @Table(name) next to one that relies on the default table name.
package edgecases.e07;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cargo_manifests")
class CargoManifest {

    @Id
    private Long id;

    private String vesselName;
}

@Entity
class DockSlot {

    @Id
    private Long id;

    private int slotNumber;
}
