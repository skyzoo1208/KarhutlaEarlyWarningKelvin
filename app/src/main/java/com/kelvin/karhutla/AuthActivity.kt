package com.kelvin.karhutla

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.kelvin.karhutla.databinding.ActivityAuthBinding

class AuthActivity : AppCompatActivity() {
    private lateinit var binding:ActivityAuthBinding
    private val db by lazy { FireDatabase(applicationContext) }
    private var registration=false
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        val sid=getSharedPreferences("local_session",MODE_PRIVATE).getLong("user_id",-1)
        if(sid>0 && db.getUser(sid)!=null){openMain();return}
        binding=ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.submitButton.setOnClickListener { submit() }
        binding.toggleButton.setOnClickListener { registration=!registration;updateForm() }
        binding.demoCitizen.setOnClickListener { fillDemo("warga@demo.example") }
        binding.demoAdmin.setOnClickListener { fillDemo("admin@demo.example") }
        binding.demoOfficer.setOnClickListener { fillDemo("petugas@demo.example") }
        updateForm()
    }
    private fun fillDemo(email:String){
        registration=false;updateForm();binding.emailInput.setText(email);binding.passwordInput.setText("Demo12345")
    }
    private fun updateForm(){
        binding.modeTitle.text=if(registration)"Buat akun pelapor" else "Masuk ke akun"
        binding.modeDescription.text=if(registration)"Akun pendaftar baru otomatis berperan Masyarakat." else "Akun simulasi tersedia untuk menguji seluruh peran."
        binding.nameLayout.visibility=if(registration)View.VISIBLE else View.GONE
        binding.phoneLayout.visibility=if(registration)View.VISIBLE else View.GONE
        binding.submitButton.text=if(registration)"Daftar sebagai masyarakat" else "Masuk"
        binding.toggleButton.text=if(registration)"Sudah punya akun? Masuk" else "Belum punya akun? Daftar"
    }
    private fun submit(){
        val email=binding.emailInput.text?.toString()?.trim().orEmpty()
        val password=binding.passwordInput.text?.toString().orEmpty()
        if(!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            binding.emailLayout.error="Isi email yang valid";return
        }
        if(password.length<8){binding.passwordLayout.error="Kata sandi minimal 8 karakter";return}
        val user=if(registration){
            val name=binding.nameInput.text?.toString()?.trim().orEmpty()
            if(name.length<2){binding.nameLayout.error="Nama minimal 2 karakter";return}
            db.register(name,email,binding.phoneInput.text?.toString().orEmpty(),password)
        }else db.login(email,password)
        if(user==null){AppUi.toast(this,if(registration)"Pendaftaran gagal. Cek data atau email sudah digunakan." else "Email atau kata sandi salah.");return}
        getSharedPreferences("local_session",MODE_PRIVATE).edit().putLong("user_id",user.id).apply()
        openMain()
    }
    private fun openMain(){startActivity(Intent(this,MainActivity::class.java));finish()}
}
