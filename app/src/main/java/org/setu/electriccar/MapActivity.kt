package org.setu.electriccar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import org.setu.electriccar.models.ChargingStation

class MapActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private var myLocation: MyLocationNewOverlay? = null

    // Asks the user for location permission; shows their position if they allow it
    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            showMyLocation()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Station Map"

        // OpenStreetMap asks every app to identify itself
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_map)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.controller.setZoom(11.0)
        map.controller.setCenter(GeoPoint(52.23, -7.10))

        showStations()

        if (hasLocationPermission()) {
            showMyLocation()
        } else {
            locationPermission.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }

    private fun showStations() {
        for (station in AppData.store.stations) {
            val available = station.chargingPoints.count { it.status == "Available" }

            val marker = Marker(map)
            marker.position = GeoPoint(station.lat, station.lng)
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.title = station.name
            marker.snippet = "$available of ${station.chargingPoints.size} points available"
            marker.setOnMarkerClickListener { _, _ ->
                showStationDialog(station)
                true
            }
            map.overlays.add(marker)
        }
        map.invalidate()
    }

    // Tapping a marker shows the station's details with a button to its points
    private fun showStationDialog(station: ChargingStation) {
        val available = station.chargingPoints.count { it.status == "Available" }
        AlertDialog.Builder(this)
            .setTitle(station.name)
            .setMessage(
                "${station.address}\n" +
                        "Open: ${station.openingHours}\n" +
                        "$available of ${station.chargingPoints.size} points available"
            )
            .setPositiveButton("View Points") { _, _ ->
                val intent = Intent(this, ListActivity::class.java)
                intent.putExtra("mode", "points")
                intent.putExtra("stationId", station.stationId)
                startActivity(intent)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun showMyLocation() {
        if (myLocation != null) return
        val overlay = MyLocationNewOverlay(GpsMyLocationProvider(this), map)
        overlay.enableMyLocation()
        map.overlays.add(overlay)
        myLocation = overlay
        map.invalidate()
    }
}