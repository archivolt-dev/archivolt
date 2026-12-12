// E15: a Kotlin entity collection exposed as a read-only List through an explicit backing field (Kotlin 2.4), instead of a private _members property.
package edgecases.e15

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table

@Entity
@Table(name = "crews")
class Crew {

    @Id
    var id: Long? = null

    @OneToMany(mappedBy = "crew")
    val members: List<CrewMember>
        field = mutableListOf<CrewMember>()

    fun addMember(member: CrewMember) {
        members.add(member)
    }
}

@Entity
@Table(name = "crew_members")
class CrewMember {

    @Id
    var id: Long? = null

    var name: String = ""

    @ManyToOne
    @JoinColumn(name = "crew_id")
    var crew: Crew? = null
}
