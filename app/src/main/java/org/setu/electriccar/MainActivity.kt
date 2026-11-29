package org.setu.electriccar

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var drawerToggle: ActionBarDrawerToggle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppData.setup(applicationContext)

        if (AppData.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ---------- Navigation drawer ----------
        drawerLayout = findViewById(R.id.drawerLayout)
        drawerToggle = ActionBarDrawerToggle(this, drawerLayout, R.string.open_drawer, R.string.close_drawer)
        drawerLayout.addDrawerListener(drawerToggle)
        drawerToggle.syncState()
        supportActionBar?.setDisplayHomeAsUpEnabled(true)   // shows the ☰ icon

        val navView = findViewById<NavigationView>(R.id.navView)
        navView.menu.findItem(R.id.nav_night).title = nightModeLabel()

        navView.setNavigationItemSelectedListener { item ->
            drawerLayout.closeDrawers()
            when (item.itemId) {
                R.id.nav_stations -> openList("stations")
                R.id.nav_map -> openMap()
                R.id.nav_vehicles -> openList("vehicles")
                R.id.nav_bookings -> openList("bookings")
                R.id.nav_night -> toggleNightMode()
                R.id.nav_logout -> logout()
            }
            true
        }

        // ---------- Menu buttons (same actions as the drawer) ----------
        findViewById<Button>(R.id.viewStationsButton).setOnClickListener { openList("stations") }
        findViewById<Button>(R.id.stationMapButton).setOnClickListener { openMap() }
        findViewById<Button>(R.id.viewVehiclesButton).setOnClickListener { openList("vehicles") }
        findViewById<Button>(R.id.myBookingsButton).setOnClickListener { openList("bookings") }

        val nightModeButton = findViewById<Button>(R.id.nightModeButton)
        nightModeButton.text = nightModeLabel()
        nightModeButton.setOnClickListener { toggleNightMode() }

        findViewById<Button>(R.id.logoutButton).setOnClickListener { logout() }
    }

    // Lets the ☰ icon in the top bar open and close the drawer
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (drawerToggle.onOptionsItemSelected(item)) {
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    // ---------- Shared actions ----------

    // One list screen, told which list to show
    private fun openList(mode: String) {
        val intent = Intent(this, ListActivity::class.java)
        intent.putExtra("mode", mode)
        startActivity(intent)
    }

    private fun openMap() {
        startActivity(Intent(this, MapActivity::class.java))
    }

    private fun nightModeLabel(): String {
        return if (AppData.isNightMode()) "Light Mode" else "Dark Mode"
    }

    private fun toggleNightMode() {
        AppData.setNightMode(!AppData.isNightMode())
    }

    private fun logout() {
        AppData.logout()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}