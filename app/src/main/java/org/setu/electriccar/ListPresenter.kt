package org.setu.electriccar

import org.setu.electriccar.models.ChargeSession
import org.setu.electriccar.models.ChargingPoint
import org.setu.electriccar.models.ChargingStation
import org.setu.electriccar.models.Route
import org.setu.electriccar.models.Vehicle

// Presenter for ListActivity: all the list logic lives here, the activity only draws the screen
class ListPresenter(
    private val view: ListActivity,
    private val mode: String,
    private val stationId: Long
) {

    // What's currently on screen, so a tap at position i maps to the right object
    private var stations: List<ChargingStation> = emptyList()
    private var points: List<ChargingPoint> = emptyList()
    private var vehicles: List<Vehicle> = emptyList()
    private var bookings: List<ChargeSession> = emptyList()
    private var selectedConnector = "All"

    fun title(): String {
        return when (mode) {
            "stations" -> "Charging Stations"
            "points" -> AppData.store.findStation(stationId)?.name ?: "Charging Points"
            "vehicles" -> "My Vehicles"
            else -> "My Bookings"
        }
    }

    fun hint(): String {
        return when (mode) {
            "stations" -> "Tap a station to view points – hold for a route"
            "points" -> "Tap an available point to book – tap your booking to cancel"
            "vehicles" -> "Tap a vehicle to edit – hold to delete"
            else -> "Tap a booking to cancel – hold to delete"
        }
    }

    // ---------- Loading the list ----------
    fun loadList() {
        when (mode) {
            "stations" -> loadStations()
            "points" -> loadPoints()
            "vehicles" -> loadVehicles()
            "bookings" -> loadBookings()
        }
    }

    fun connectorTypes(): List<String> {
        val types = ArrayList<String>()
        types.add("All")
        for (station in AppData.store.stations) {
            for (point in station.chargingPoints) {
                val type = point.connector?.connectorType ?: continue
                if (!types.contains(type)) {
                    types.add(type)
                }
            }
        }
        return types
    }

    fun onFilter(selected: String) {
        selectedConnector = selected
        loadList()
    }

    private fun loadStations() {
        stations = if (selectedConnector == "All") {
            AppData.store.stations
        } else {
            AppData.store.stations.filter { station ->
                station.chargingPoints.any { it.connector?.connectorType == selectedConnector }
            }
        }
        view.showRows(stations.map { station ->
            val available = station.chargingPoints.count { it.status == "Available" }
            Row(
                station.name,
                station.address,
                "Open: ${station.openingHours} – $available of ${station.chargingPoints.size} points available"
            )
        })
    }

    private fun loadPoints() {
        val station = AppData.store.findStation(stationId) ?: return
        points = station.chargingPoints
        view.showRows(points.map { point ->
            val booking = AppData.store.findBookingForPoint(point)
            val status = if (booking != null && booking.userId == AppData.currentUser?.userId) {
                "Your booking – ${booking.startTime}"
            } else {
                point.status
            }
            Row(
                "Point ${point.pointId} – ${point.connector?.connectorType ?: "none"}",
                "${point.powerOutput} kW – €${point.pricePerKwh}/kWh",
                status
            )
        })
    }

    private fun loadVehicles() {
        vehicles = AppData.currentUser?.vehicles ?: emptyList()
        view.showRows(vehicles.map { vehicle ->
            Row(
                "${vehicle.make} ${vehicle.model}",
                "Battery: ${vehicle.batteryCapacity} kWh – Range: ~${vehicle.getRange()} km",
                "Connector: ${vehicle.connectorType}"
            )
        })
    }

    private fun loadBookings() {
        val userId = AppData.currentUser?.userId
        bookings = AppData.store.sessions
            .filter { it.userId == userId }
            .sortedBy { it.status != "Booked" }

        val upcoming = bookings.count { it.status == "Booked" }
        view.setTitleText("My Bookings ($upcoming upcoming)")

        view.showRows(bookings.map { booking ->
            Row(
                booking.stationName,
                "Point ${booking.chargingPoint?.pointId} – ${booking.vehicle?.make} ${booking.vehicle?.model}",
                "${booking.startTime} – ${booking.status}"
            )
        })
    }

    // ---------- Taps ----------
    fun onItemClick(index: Int) {
        when (mode) {
            "stations" -> view.openPoints(stations[index].stationId)
            "points" -> onPointTapped(points[index])
            "vehicles" -> view.openVehicleForm(vehicles[index].vehicleId)
            "bookings" -> {
                val booking = bookings[index]
                if (booking.status == "Booked") {
                    view.confirm("Cancel booking", "Cancel your booking at ${booking.stationName}?") {
                        cancelBooking(booking)
                    }
                }
            }
        }
    }

    fun onItemLongClick(index: Int) {
        when (mode) {
            "stations" -> view.askRoute(stations[index])
            "points" -> onPointTapped(points[index])
            "vehicles" -> {
                val vehicle = vehicles[index]
                view.confirm("Delete vehicle", "Delete ${vehicle.make} ${vehicle.model}?") {
                    AppData.currentUser?.vehicles?.remove(vehicle)
                    AppData.store.save()
                    loadList()
                }
            }
            "bookings" -> {
                val booking = bookings[index]
                view.confirm("Delete booking", "Delete this booking from your list?") {
                    if (booking.status == "Booked") {
                        booking.chargingPoint?.status = "Available"
                    }
                    AppData.store.deleteBooking(booking.sessionId)
                    loadList()
                }
            }
        }
    }

    private fun onPointTapped(point: ChargingPoint) {
        val station = AppData.store.findStation(stationId) ?: return
        val booking = AppData.store.findBookingForPoint(point)
        if (point.status == "Available") {
            view.openBooking(station.stationId, point.pointId)
        } else if (booking != null && booking.userId == AppData.currentUser?.userId) {
            view.confirm("Cancel booking", "Cancel your booking for ${booking.startTime}?") {
                cancelBooking(booking)
            }
        } else {
            view.showMessage("Not available", "This point is already booked.")
        }
    }

    private fun cancelBooking(booking: ChargeSession) {
        booking.status = "Cancelled"
        booking.chargingPoint?.status = "Available"
        AppData.store.save()
        loadList()
    }

    // ---------- Buttons ----------
    fun onAddClicked() {
        view.openVehicleForm(null)
    }

    fun onDeleteAllClicked() {
        if (mode == "vehicles") {
            val userVehicles = AppData.currentUser?.vehicles ?: return
            if (userVehicles.isEmpty()) {
                view.showMessage("Delete all", "You have no vehicles to delete.")
                return
            }
            view.confirm("Delete all vehicles", "Delete all ${userVehicles.size} of your vehicles? This can't be undone.") {
                userVehicles.clear()
                AppData.store.save()
                loadList()
            }
        } else if (mode == "bookings") {
            val userId = AppData.currentUser?.userId ?: return
            val count = AppData.store.sessions.count { it.userId == userId }
            if (count == 0) {
                view.showMessage("Delete all", "You have no bookings to delete.")
                return
            }
            view.confirm("Delete all bookings", "Delete all $count of your bookings? Any upcoming ones will be cancelled.") {
                AppData.store.deleteAllBookings(userId)
                loadList()
            }
        }
    }

    // ---------- Route ----------
    fun onRouteEntered(station: ChargingStation, start: String, distanceText: String) {
        val distance = distanceText.toIntOrNull()
        if (start.isBlank() || distance == null || distance <= 0) {
            view.showMessage("Route", "Enter a start location and a distance above 0.")
            return
        }
        val route = Route(station.stationId.toInt(), start.trim(), station.name, distance, 0.0)
        route.calculateRoute()
        view.showMessage(
            "Route to ${station.name}",
            "From: ${route.startLocation}\n" +
                    "To: ${route.destination}\n" +
                    "Distance: ${route.distance} km\n" +
                    "Estimated time: ${(route.estTime * 60).toInt()} minutes"
        )
    }
}