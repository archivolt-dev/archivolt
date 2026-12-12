// E11 (robustness variant): Kotlin field injection through a lateinit var annotated with @Autowired.
package edgecases.e11

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component

@Component
class DriverShiftPlanner {

    @Autowired
    lateinit var shiftCalendar: ShiftCalendar

    lateinit var notUsedForInjection: String

    fun plan() = shiftCalendar.nextFreeSlot(
}

interface ShiftCalendar {
    fun nextFreeSlot(): String
}
