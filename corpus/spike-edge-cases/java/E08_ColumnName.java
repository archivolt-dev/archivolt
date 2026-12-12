// E08: @Column(name) overrides the column name; a field without @Column keeps the default; @Transient is not persisted.
package edgecases.e08;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDate;

@Entity
@Table(name = "containers")
class Container {

    @Id
    @Column(name = "container_id")
    private Long id;

    @Column(name = "iso_code", nullable = false, length = 4)
    private String isoCode;

    private LocalDate inspectedOn;

    @Transient
    private boolean selectedInUi;
}
