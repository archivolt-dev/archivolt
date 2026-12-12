// E10: Kotlin primary constructor injection; a plain constructor parameter (not a property) is injected too.
package edgecases.e10

import org.springframework.stereotype.Service

@Service
class FleetMaintenanceService(
    private val vehicleRegistry: VehicleRegistry,
    val workshopScheduler: WorkshopScheduler,
    alertSink: AlertSink,
) {
    private val alerts = alertSink
    private var pendingJobs: Int = 0
}

interface VehicleRegistry

interface WorkshopScheduler

interface AlertSink
