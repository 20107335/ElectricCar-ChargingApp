package org.setu.electriccar

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import org.setu.electriccar.models.User

class LoginActivity : AppCompatActivity() {

    private lateinit var nameInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var messageText: TextView
    private lateinit var loginButton: MaterialButton
    private lateinit var registerButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val start = System.currentTimeMillis()
        splash.setKeepOnScreenCondition { System.currentTimeMillis() - start < 1500 }

        super.onCreate(savedInstanceState)
        AppData.setup(applicationContext)

        // Already logged in (locally and with Firebase)? Skip straight to the menu
        if (AppData.currentUser != null && FirebaseAuth.getInstance().currentUser != null) {
            openMenu()
            return
        }

        enableEdgeToEdge()

        val title = TextView(this).apply {
            text = "Waterford Electric Car Parking"
            textSize = 26f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }
        nameInput = EditText(this).apply { hint = "Name (only needed to register)" }
        emailInput = EditText(this).apply {
            hint = "Email"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        passwordInput = EditText(this).apply {
            hint = "Password (at least 6 characters)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        messageText = TextView(this).apply { setPadding(0, 16, 0, 16) }
        loginButton = MaterialButton(this).apply { text = "Login" }
        registerButton = MaterialButton(this).apply { text = "Register" }

        loginButton.setOnClickListener { login() }
        registerButton.setOnClickListener { register() }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(title)
            addView(nameInput)
            addView(emailInput)
            addView(passwordInput)
            addView(messageText)
            addView(loginButton)
            addView(registerButton)
        }
        setContentView(root)

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left + 48, systemBars.top + 48, systemBars.right + 48, systemBars.bottom + 48)
            insets
        }
    }

    private fun login() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (email.isEmpty() || password.isEmpty()) {
            messageText.text = "Enter your email and password."
            return
        }

        setBusy(true, "Logging in...")
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                // Firebase checked the password; now get (or make) the local user record
                val user = AppData.store.findUser(email)
                    ?: User(name = email.substringBefore("@"), email = email).also { AppData.store.createUser(it) }
                AppData.login(user)
                AppData.downloadFromCloud { openMenu() }
            }
            .addOnFailureListener { e ->
                setBusy(false, "Login failed: ${e.message}")
            }
    }

    private fun register() {
        val name = nameInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            messageText.text = "Fill in name, email and password to register."
            return
        }
        if (password.length < 6) {
            messageText.text = "Password must be at least 6 characters."
            return
        }

        setBusy(true, "Creating account...")
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val user = AppData.store.findUser(email)
                    ?: User(name = name, email = email).also { AppData.store.createUser(it) }
                AppData.login(user)
                AppData.uploadToCloud()
                openMenu()
            }
            .addOnFailureListener { e ->
                setBusy(false, "Register failed: ${e.message}")
            }
    }

    // Disables the buttons while Firebase is working, and shows a status message
    private fun setBusy(busy: Boolean, message: String) {
        loginButton.isEnabled = !busy
        registerButton.isEnabled = !busy
        messageText.text = message
    }

    private fun openMenu() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}