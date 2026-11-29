package org.setu.electriccar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.setu.electriccar.models.Vehicle
import java.util.Calendar
import java.util.Locale

// View: only draws the form and passes inputs to AddEditPresenter
class AddEditActivity : AppCompatActivity() {

    private lateinit var presenter: AddEditPresenter

    private lateinit var formTitle: TextView
    private lateinit var infoText: TextView
    private lateinit var messageText: TextView
    private lateinit var saveButton: Button
    private lateinit var makeInput: EditText
    private lateinit var modelInput: EditText
    private lateinit var batteryInput: EditText
    private lateinit var connectorInput: EditText
    private lateinit var vehicleSpinner: Spinner
    private lateinit var dateInput: EditText
    private lateinit var timeInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_edit)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.addEditRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        formTitle = findViewById(R.id.formTitle)
        infoText = findViewById(R.id.infoText)
        messageText = findViewById(R.id.messageText)
        saveButton = findViewById(R.id.saveButton)
        makeInput = findViewById(R.id.makeInput)
        modelInput = findViewById(R.id.modelInput)
        batteryInput = findViewById(R.id.batteryInput)
        connectorInput = findViewById(R.id.connectorInput)
        vehicleSpinner = findViewById(R.id.vehicleSpinner)
        dateInput = findViewById(R.id.dateInput)
        timeInput = findViewById(R.id.timeInput)

        presenter = AddEditPresenter(this)

        saveButton.setOnClickListener {
            if (presenter.mode == "booking") {
                presenter.onConfirmBooking(
                    vehicleSpinner.selectedItemPosition,
                    dateInput.text.toString(),
                    timeInput.text.toString()
                )
            } else {
                presenter.onSaveVehicle(
                    makeInput.text.toString(),
                    modelInput.text.toString(),
                    batteryInput.text.toString(),
                    connectorInput.text.toString()
                )
            }
        }

        findViewById<Button>(R.id.cancelButton).setOnClickListener { finish() }

        presenter.start(
            intent.getStringExtra("mode") ?: "vehicle",
            intent.getLongExtra("vehicleId", -1L),
            intent.getLongExtra("stationId", -1L),
            intent.getLongExtra("pointId", -1L)
        )
    }

    // ---------- Called by the presenter ----------

    fun showVehicleForm(title: String, buttonText: String, vehicle: Vehicle?) {
        findViewById<LinearLayout>(R.id.vehicleFields).visibility = View.VISIBLE
        formTitle.text = title
        saveButton.text = buttonText
        if (vehicle != null) {
            makeInput.setText(vehicle.make)
            modelInput.setText(vehicle.model)
            batteryInput.setText(vehicle.batteryCapacity.toString())
            connectorInput.setText(vehicle.connectorType)
        }
    }

    fun showBookingForm(title: String, buttonText: String, info: String,
                        vehicleNames: List<String>, today: String) {
        findViewById<LinearLayout>(R.id.bookingFields).visibility = View.VISIBLE
        formTitle.text = title
        saveButton.text = buttonText

        infoText.visibility = View.VISIBLE
        infoText.text = info

        vehicleSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, vehicleNames)

        dateInput.setText(today)
        dateInput.setOnClickListener { showDatePicker() }
        timeInput.setOnClickListener { showTimePicker() }
    }

    fun disableSave(message: String) {
        messageText.text = message
        saveButton.isEnabled = false
    }

    fun showError(message: String) {
        messageText.text = message
    }

    fun close() {
        finish()
    }

    // ---------- Pickers (pure UI) ----------

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val dialog = DatePickerDialog(
            this,
            { _, year, month, day ->
                // month starts at 0 (January = 0), so add 1
                dateInput.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d", day, month + 1, year))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = System.currentTimeMillis()
        dialog.show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val dialog = TimePickerDialog(
            this,
            { _, hour, minute ->
                timeInput.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute))
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )
        dialog.show()
    }
}