// E09: an entity inherits persistent fields from a @MappedSuperclass, which has no table of its own.
package edgecases.e09;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Table;
import java.time.Instant;

@MappedSuperclass
abstract class AuditedRecord {

    @Id
    private Long id;

    @Column(name = "created_at")
    private Instant createdAt;
}

@Entity
@Table(name = "berth_bookings")
class BerthBooking extends AuditedRecord {

    private String berthCode;
}
