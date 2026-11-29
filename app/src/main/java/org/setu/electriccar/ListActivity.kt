package org.setu.electriccar

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.setu.electriccar.models.ChargingStation

// View: only draws the screen and passes user actions to ListPresenter
class ListActivity : AppCompatActivity() {

    private lateinit var presenter: ListPresenter
    private lateinit var titleText: TextView
    private lateinit var emptyText: TextView
    private lateinit var recyclerView: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        enableEdgeToEdge()
        setContentView(R.layout.activity_list)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.listRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val mode = intent.getStringExtra("mode") ?: "stations"
        val stationId = intent.getLongExtra("stationId", -1L)
        presenter = ListPresenter(this, mode, stationId)

        titleText = findViewById(R.id.listTitle)
        emptyText = findViewById(R.id.emptyText)
        recyclerView = findViewById(R.id.listRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val hintText = findViewById<TextView>(R.id.hintText)
        val connectorSpinner = findViewById<Spinner>(R.id.connectorSpinner)
        val filterButton = findViewById<Button>(R.id.filterButton)
        val addButton = findViewById<Button>(R.id.addButton)
        val deleteAllButton = findViewById<Button>(R.id.deleteAllButton)

        titleText.text = presenter.title()
        hintText.text = presenter.hint()

        // Show only the controls this list needs
        when (mode) {
            "stations" -> {
                connectorSpinner.adapter = ArrayAdapter(
                    this, android.R.layout.simple_spinner_dropdown_item, presenter.connectorTypes()
                )
                connectorSpinner.visibility = View.VISIBLE
                filterButton.visibility = View.VISIBLE
                filterButton.setOnClickListener {
                    presenter.onFilter(connectorSpinner.selectedItem.toString())
                }
            }
            "vehicles" -> {
                addButton.visibility = View.VISIBLE
                addButton.setOnClickListener { presenter.onAddClicked() }
                deleteAllButton.visibility = View.VISIBLE
                deleteAllButton.setOnClickListener { presenter.onDeleteAllClicked() }
            }
            "bookings" -> {
                deleteAllButton.visibility = View.VISIBLE
                deleteAllButton.setOnClickListener { presenter.onDeleteAllClicked() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        presenter.loadList()
    }

    // ---------- Called by the presenter ----------

    fun showRows(rows: List<Row>) {
        recyclerView.adapter = ItemAdapter(
            rows,
            { index -> presenter.onItemClick(index) },
            { index -> presenter.onItemLongClick(index) }
        )
        emptyText.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    fun setTitleText(text: String) {
        titleText.text = text
    }

    fun openPoints(stationId: Long) {
        val intent = Intent(this, ListActivity::class.java)
        intent.putExtra("mode", "points")
        intent.putExtra("stationId", stationId)
        startActivity(intent)
    }

    fun openBooking(stationId: Long, pointId: Long) {
        val intent = Intent(this, AddEditActivity::class.java)
        intent.putExtra("mode", "booking")
        intent.putExtra("stationId", stationId)
        intent.putExtra("pointId", pointId)
        startActivity(intent)
    }

    fun openVehicleForm(vehicleId: Long?) {
        val intent = Intent(this, AddEditActivity::class.java)
        intent.putExtra("mode", "vehicle")
        if (vehicleId != null) {
            intent.putExtra("vehicleId", vehicleId)
        }
        startActivity(intent)
    }

    fun askRoute(station: ChargingStation) {
        val startInput = EditText(this).apply { hint = "Start location" }
        val distanceInput = EditText(this).apply {
            hint = "Distance (km)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 0)
            addView(startInput)
            addView(distanceInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Route to ${station.name}")
            .setView(layout)
            .setPositiveButton("Calculate") { _, _ ->
                presenter.onRouteEntered(station, startInput.text.toString(), distanceInput.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun confirm(title: String, message: String, onYes: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Yes") { _, _ -> onYes() }
            .setNegativeButton("No", null)
            .show()
    }

    fun showMessage(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}