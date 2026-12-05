package com.kelvin.karhutla

import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelvin.karhutla.databinding.ActivityAgencyBinding
import java.util.Locale

class AgencyActivity:AppCompatActivity(){
    private lateinit var binding:ActivityAgencyBinding
    private val db by lazy {FireDatabase(applicationContext)}
    private lateinit var admin:User
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        val id=getSharedPreferences("local_session",MODE_PRIVATE).getLong("user_id",-1)
        val u=db.getUser(id)
        if(u?.role!="Admin"){finish();return}
        admin=u
        binding=ActivityAgencyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener{finish()}
        binding.addAgencyButton.setOnClickListener { chooseCreation() }
        render()
    }
    private fun render(){
        binding.agencyList.removeAllViews()
        db.agencies().forEach { a ->
            val content="Pusat area: ${AppUi.formatCoords(a.lat,a.lon)}\nBatas contoh: ${String.format(Locale.US,"%.3f..%.3f lat | %.3f..%.3f lon",a.south,a.north,a.west,a.east)}\nBukan instansi/area resmi."
            binding.agencyList.addView(AppUi.makeEventCard(this,a.name,content) {showActions(a)})
        }
    }
    private fun chooseCreation(){
        MaterialAlertDialogBuilder(this).setTitle("Kelola data simulasi")
            .setItems(arrayOf("Tambah instansi / area", "Tambah akun petugas")){_,which->
                if(which==0)showForm() else showOfficerForm()
            }.show()
    }
    private fun showActions(a:Agency){
        MaterialAlertDialogBuilder(this).setTitle(a.name)
            .setItems(arrayOf("Edit nama dan batas area", "Nonaktifkan instansi simulasi")){_,which->
                if(which==0)showForm(a) else MaterialAlertDialogBuilder(this)
                    .setTitle("Nonaktifkan instansi?")
                    .setMessage("Area ini tidak lagi digunakan sebagai rekomendasi baru. Penugasan lama tetap tersimpan sebagai riwayat.")
                    .setNegativeButton("Batal",null)
                    .setPositiveButton("Nonaktifkan"){_,_->if(db.deactivateAgency(admin,a.id))render()}.show()
            }.show()
    }
    private fun showOfficerForm(){
        val holder=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(AppUi.dp(this@AgencyActivity,20),0,AppUi.dp(this@AgencyActivity,20),0)}
        fun field(hint:String):EditText=EditText(this).apply{this.hint=hint;setSingleLine(true);holder.addView(this)}
        val name=field("Nama petugas demo")
        val email=field("Email petugas")
        val password=field("Password demo (min. 8 karakter)")
        MaterialAlertDialogBuilder(this).setTitle("Buat akun petugas simulasi")
            .setMessage("Akun ini hanya digunakan di database lokal; tidak mewakili pegawai instansi resmi.")
            .setView(holder).setNegativeButton("Batal",null)
            .setPositiveButton("Simpan"){_,_->
                val created=db.createOfficer(admin,name.text.toString().trim(),email.text.toString().trim(),password.text.toString())
                AppUi.toast(this,if(created!=null)"Akun petugas lokal berhasil dibuat" else "Validasi gagal atau email sudah dipakai")
            }.show()
    }
    private fun showForm(existing:Agency?=null){
        val holder=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(AppUi.dp(this@AgencyActivity,20),0,AppUi.dp(this@AgencyActivity,20),0)}
        fun field(hint:String):EditText=EditText(this).apply{this.hint=hint;setSingleLine(true);holder.addView(this)}
        val name=field("Nama posko contoh")
        val lat=field("Latitude pusat (contoh 5.18)")
        val lon=field("Longitude pusat (contoh 97.14)")
        val span=field("Radius area kotak (derajat, contoh 0.10)")
        existing?.let{
            name.setText(it.name);lat.setText(it.lat.toString());lon.setText(it.lon.toString());span.setText(((it.north-it.south)/2.0).toString())
        }
        MaterialAlertDialogBuilder(this).setTitle(if(existing==null)"Tambah wilayah uji" else "Ubah wilayah uji")
            .setMessage("Hanya data geospasial simulasi; tidak menandakan kerja sama atau cakupan resmi.")
            .setView(holder).setNegativeButton("Batal",null)
            .setPositiveButton("Simpan"){_,_->
                val a=lat.text.toString().toDoubleOrNull()
                val b=lon.text.toString().toDoubleOrNull()
                val c=span.text.toString().toDoubleOrNull()
                if(a==null || b==null || c==null || c<=0.0 || c>1.0 || !FireRules.validCoordinates(a,b) || name.text.isBlank())AppUi.toast(this,"Periksa nama dan koordinat yang valid")
                else if ((existing==null && db.addAgency(admin,name.text.toString().trim(),a,b,c)>0) ||
                    (existing!=null && db.updateAgency(admin,existing.id,name.text.toString().trim(),a,b,c)))render()
                else AppUi.toast(this,"Penyimpanan area gagal")
            }.show()
    }
}
