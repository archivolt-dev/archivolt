// E14 (robustness variant): a Kotlin JPA entity with mapping annotations on primary constructor properties and an explicit @Table(name).
package edgecases.e14

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "fuel_cards") ???
class FuelCard(
    @Id
    var id: Long? = null,

    @Column(name = "card_number")
    var number: String = "",

    var monthlyLimit: Int = 0,
)
