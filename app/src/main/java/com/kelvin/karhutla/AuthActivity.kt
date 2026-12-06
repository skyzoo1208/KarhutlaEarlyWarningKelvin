package com.kelvin.karhutla

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.kelvin.karhutla.databinding.ActivityAuthBinding

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding

    private val db by lazy {
        FireDatabase(applicationContext)
    }

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    private var registration = false
    private var demoMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SessionGate.current(this, db) != null) {
            openMain()
            return
        }

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Pulihkan sesi Firebase jika pengguna sebelumnya
        // sudah login, tetapi sesi lokal belum tersedia.
        auth.currentUser?.let { cloud ->
            val local = db.firebaseCitizen(
                cloud.uid,
                cloud.displayName.orEmpty(),
                cloud.email.orEmpty(),
                ""
            )

            if (local != null) {
                SessionGate.saveFirebase(this, local, cloud.uid)
                openMain()
                return
            }

            auth.signOut()
        }

        binding.submitButton.setOnClickListener {
            submit()
        }

        binding.toggleButton.setOnClickListener {
            registration = !registration
            demoMode = false
            updateForm()
        }

        binding.demoCitizen.setOnClickListener {
            fillDemo("warga@demo.example")
        }

        binding.demoAdmin.setOnClickListener {
            fillDemo("admin@demo.example")
        }

        binding.demoOfficer.setOnClickListener {
            fillDemo("petugas@demo.example")
        }

        // Jangan tampilkan akses demo pada APK release.
        val isDebuggable =
            (applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE) != 0

        if (!isDebuggable) {
            binding.demoCitizen.visibility = View.GONE
            binding.demoAdmin.visibility = View.GONE
            binding.demoOfficer.visibility = View.GONE
        }

        updateForm()
    }

    private fun fillDemo(email: String) {
        registration = false
        demoMode = true

        updateForm()

        binding.emailInput.setText(email)
        binding.passwordInput.setText("Demo12345")
    }

    private fun updateForm() {
        binding.nameLayout.visibility =
            if (registration) View.VISIBLE else View.GONE

        binding.phoneLayout.visibility =
            if (registration) View.VISIBLE else View.GONE

        binding.modeTitle.text = getString(
            if (registration) R.string.auth_register_title
            else R.string.auth_login_title
        )

        binding.modeDescription.text = getString(
            if (demoMode) {
                R.string.auth_demo_description
            } else if (registration) {
                R.string.auth_register_description
            } else {
                R.string.auth_login_description
            }
        )

        binding.submitButton.text = getString(
            if (registration) R.string.register else R.string.login
        )

        binding.toggleButton.text = getString(
            if (registration) {
                R.string.auth_toggle_login
            } else {
                R.string.auth_toggle_register
            }
        )
    }

    private fun submit() {
        binding.emailLayout.error = null
        binding.passwordLayout.error = null
        binding.nameLayout.error = null

        val email = binding.emailInput.text
            ?.toString()?.trim()?.lowercase().orEmpty()

        val password = binding.passwordInput.text
            ?.toString().orEmpty()

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            binding.emailLayout.error = getString(R.string.invalid_email)
            return
        }

        if (password.length < 8) {
            binding.passwordLayout.error = getString(R.string.password_min_length)
            return
        }

        if (demoMode) {
            val user = db.login(email, password)

            if (user != null) {
                SessionGate.saveDemo(this, user)
                openMain()
            } else {
                AppUi.toast(this, "Akun demo tidak valid")
            }
            return
        }

        val name = binding.nameInput.text
            ?.toString()?.trim().orEmpty()

        val phone = binding.phoneInput.text
            ?.toString()?.trim().orEmpty()

        if (registration && name.length < 2) {
            binding.nameLayout.error = getString(R.string.required_name)
            return
        }

        binding.submitButton.isEnabled = false

        val task = if (registration) {
            auth.createUserWithEmailAndPassword(
                email, password
            )
        } else {
            auth.signInWithEmailAndPassword(
                email, password
            )
        }

        task.addOnCompleteListener(this) { result ->
            binding.submitButton.isEnabled = true

            if (!result.isSuccessful) {
                AppUi.toast(
                    this,
                    result.exception?.localizedMessage
                        ?: "Autentikasi gagal. Periksa koneksi dan akun."
                )
                return@addOnCompleteListener
            }

            val cloud = auth.currentUser

            if (cloud == null) {
                AppUi.toast(this, "Sesi Firebase tidak tersedia")
                return@addOnCompleteListener
            }

            if (registration) {
                cloud.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                )
            }

            completeCloudLogin(cloud, name, phone)
        }
    }

    private fun completeCloudLogin(
        cloud: FirebaseUser,
        name: String,
        phone: String
    ) {
        val local = db.firebaseCitizen(
            uid = cloud.uid,
            name = if (name.isNotBlank()) name
                   else cloud.displayName.orEmpty(),
            email = cloud.email.orEmpty(),
            phone = phone
        )

        if (local == null) {
            auth.signOut()

            AppUi.toast(
                this,
                "Akun Firebase gagal dihubungkan. " +
                "Gunakan email yang belum terdaftar " +
                "sebagai akun demo/lokal."
            )
            return
        }

        SessionGate.saveFirebase(
            this, local, cloud.uid
        )

        openMain()
    }

    private fun openMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
        )
        finish()
    }
}
