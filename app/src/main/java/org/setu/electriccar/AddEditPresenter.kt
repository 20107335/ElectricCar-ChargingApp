package org.setu.electriccar

import org.setu.electriccar.models.ChargeSession
import org.setu.electriccar.models.ChargingPoint
import org.setu.electriccar.models.ChargingStation
import org.setu.electriccar.models.Vehicle
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Presenter for AddEditActivity: validation and saving live here, the activity only draws the form
class AddEditPresenter(private val view: AddEditActivity) {

    // "vehicle" = add/edit a vehicle, "booking" = book a charging point
    var mode = "vehicle"
        private set

    private var editingVehicle: Vehicle? = null
    private var station: ChargingStation? = null
    private var point: ChargingPoint? = null
    private var vehicles: List<Vehicle> = emptyList()

    fun start(mode: String, vehicleId: Long, stationId: Long, pointId: Long) {
        this.mode = mode
        if (mode == "booking") {
            startBooking(stationId, pointId)
        } else {
            startVehicle(vehicleId)
        }
    }

    // ---------- Vehicle ----------
    private fun startVehicle(vehicleId: Long) {
        editingVehicle = AppData.currentUser?.vehicles?.find { it.vehicleId == vehicleId }
        val vehicle = editingVehicle
        if (vehicle != null) {
            view.showVehicleForm("Edit Vehicle", "Save Changes", vehicle)
        } else {
            view.showVehicleForm("Add Vehicle", "Add Vehicle", null)
        }
    }

    fun onSaveVehicle(make: String, model: String, batteryText: String, connector: String) {
        val battery = batteryText.trim().toIntOrNull()

        if (make.isBlank() || model.isBlank() || connector.isBlank()) {
            view.showError("Fill in every field.")
            return
        }
        if (battery == null || battery <= 0) {
            view.showError("Battery capacity must be a number above 0.")
            return
        }

        val user = AppData.currentUser ?: return
        val vehicle = editingVehicle

        if (vehicle != null) {
            vehicle.make = make.trim()
            vehicle.model = model.trim()
            vehicle.batteryCapacity = battery
            vehicle.connectorType = connector.trim()
        } else {
            val newId = (user.vehicles.maxOfOrNull { it.vehicleId } ?: 0L) + 1
            user.vehicles.add(Vehicle(newId, make.trim(), model.trim(), battery, connector.trim()))
        }

        AppData.store.save()
        view.close()
    }

    // ---------- Booking ----------
    private fun startBooking(stationId: Long, pointId: Long) {
        station = AppData.store.findStation(stationId)
        point = station?.chargingPoints?.find { it.pointId == pointId }

        val currentStation = station
        val currentPoint = point
        if (currentStation == null || currentPoint == null) {
            view.close()
            return
        }

        vehicles = AppData.currentUser?.vehicles ?: emptyList()

        val info = "${currentStation.name} – Point ${currentPoint.pointId}\n" +
                "${currentPoint.powerOutput} kW – €${currentPoint.pricePerKwh}/kWh\n" +
                "Connector: ${currentPoint.connector?.connectorType ?: "none"}"
        val vehicleNames = vehicles.map { "${it.make} ${it.model} (${it.connectorType})" }
        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

        view.showBookingForm("Book a Charging Point", "Confirm Booking", info, vehicleNames, today)

        if (vehicles.isEmpty()) {
            view.disableSave("Add a vehicle in My Vehicles before booking.")
        }
    }

    fun onConfirmBooking(vehicleIndex: Int, date: String, time: String) {
        val currentStation = station ?: return
        val currentPoint = point ?: return
        if (vehicles.isEmpty() || vehicleIndex < 0) return

        val vehicle = vehicles[vehicleIndex]

        val format = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        format.isLenient = false

        val bookedDate = try {
            format.parse("${date.trim()} ${time.trim()}")
        } catch (e: ParseException) {
            null
        }

        if (bookedDate == null) {
            view.showError("Pick a date and a time.")
            return
        }
        if (bookedDate.before(Date())) {
            view.showError("Pick a time in the future.")
            return
        }

        val pointConnector = currentPoint.connector?.connectorType ?: ""
        if (!pointConnector.equals(vehicle.connectorType, ignoreCase = true)) {
            view.showError("This point uses $pointConnector but your " +
                    "${vehicle.make} ${vehicle.model} uses ${vehicle.connectorType}.")
            return
        }
        if (currentPoint.status != "Available") {
            view.showError("This point is no longer available.")
            return
        }

        currentPoint.status = "Booked"
        AppData.store.createBooking(
            ChargeSession(
                startTime = format.format(bookedDate),
                status = "Booked",
                chargingPoint = currentPoint,
                userId = AppData.currentUser?.userId ?: 0,
                vehicle = vehicle,
                stationName = currentStation.name
            )
        )
        view.close()
    }
}