package com.kelvin.karhutla

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelvin.karhutla.databinding.ActivityReportFormBinding
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class ReportFormActivity:AppCompatActivity(){
    private lateinit var binding:ActivityReportFormBinding
    private val db by lazy{FireDatabase(applicationContext)}
    private val photos=mutableListOf<String>()
    private var gotLocation=false
    private val gpsPermission=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if(granted.values.any { it })getLocation() else AppUi.toast(this,"Izin lokasi ditolak. Anda tetap dapat memasukkan koordinat manual.")
    }
    private val chooseMap=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ result ->
        if(result.resultCode==RESULT_OK){
            val a=result.data?.getDoubleExtra("lat",Double.NaN)?:Double.NaN
            val b=result.data?.getDoubleExtra("lon",Double.NaN)?:Double.NaN
            if(FireRules.validCoordinates(a,b)){setCoordinates(a,b);binding.locationAccuracy.text="Titik peta dipilih secara manual"}
        }
    }
    private val gallery=registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.forEach {uri -> if(photos.size<3)importPhoto(uri)}
        updatePhotos()
    }
    private val camera=registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if(bitmap!=null && photos.size<3){
            try {
                val file=newPhotoFile()
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG,78,it) }
                if(file.length()<=5_000_000L)photos.add(file.name) else {file.delete();AppUi.toast(this,"Foto melebihi 5 MB")}
            }catch(error:Exception){AppUi.toast(this,"Tidak dapat menyimpan foto kamera: ${error.localizedMessage}")}
            updatePhotos()
        }
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        val id=getSharedPreferences("local_session",MODE_PRIVATE).getLong("user_id",-1)
        if(db.getUser(id)?.role!="Masyarakat"){finish();return}
        binding=ActivityReportFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener{finish()}
        binding.kindSpinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,listOf("Asap terpantau","Api terbuka","Indikasi lain"))
        binding.timeInput.setText(SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date()))
        binding.timeInput.setOnClickListener { chooseTime() }
        binding.gpsButton.setOnClickListener { requireLocation() }
        binding.mapButton.setOnClickListener {
            val i=Intent(this,MapPickerActivity::class.java)
            val a=binding.latInput.text?.toString()?.toDoubleOrNull()
            val b=binding.lonInput.text?.toString()?.toDoubleOrNull()
            if(a!=null&&b!=null&&FireRules.validCoordinates(a,b)){i.putExtra("lat",a);i.putExtra("lon",b)}
            chooseMap.launch(i)
        }
        binding.galleryButton.setOnClickListener{if(photos.size>=3)AppUi.toast(this,"Maksimal 3 foto")else gallery.launch("image/*")}
        binding.cameraButton.setOnClickListener{if(photos.size>=3)AppUi.toast(this,"Maksimal 3 foto")else camera.launch(null)}
        binding.reviewButton.setOnClickListener{review()}
        savedInstanceState?.getStringArrayList("photos")?.let{photos.addAll(it.filter{filename->File(filesDir,"report_photos/${File(filename).name}").isFile})}
        if(savedInstanceState?.getBoolean("got_location")==true)gotLocation=true
        updatePhotos()
    }
    override fun onSaveInstanceState(outState:Bundle){outState.putStringArrayList("photos",ArrayList(photos));outState.putBoolean("got_location",gotLocation);super.onSaveInstanceState(outState)}
    private fun chooseTime(){
        val c=Calendar.getInstance()
        DatePickerDialog(this,{_,year,month,day->
            TimePickerDialog(this,{_,hour,minute->
                binding.timeInput.setText(String.format(Locale.US,"%04d-%02d-%02d %02d:%02d",year,month+1,day,hour,minute))
            },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true).show()
        },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
    }
    private fun requireLocation(){
        val fine=ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
        val coarse=ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
        if(!fine&&!coarse)gpsPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION)) else getLocation()
    }
    private fun getLocation(){
        val manager=getSystemService(LOCATION_SERVICE) as LocationManager
        val provider=when{
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) && ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)->LocationManager.NETWORK_PROVIDER
            else->{AppUi.toast(this,"Layanan lokasi tidak aktif. Aktifkan GPS atau isi koordinat manual.");return}
        }
        binding.locationAccuracy.text="Mengambil lokasi GPS..."
        try {
            if(Build.VERSION.SDK_INT>=30){
                manager.getCurrentLocation(provider,null,mainExecutor){loc ->
                    if(loc!=null)receiveLocation(loc) else AppUi.toast(this,"Lokasi belum ditemukan. Isi titik secara manual.")
                }
            } else {
                manager.requestSingleUpdate(provider,object:LocationListener {
                    override fun onLocationChanged(location:Location){receiveLocation(location)}
                },Looper.getMainLooper())
            }
        }catch(error:SecurityException){AppUi.toast(this,"Izin lokasi belum diberikan")}
    }
    private fun receiveLocation(location:Location){
        setCoordinates(location.latitude,location.longitude)
        binding.locationAccuracy.text="Titik awal dari GPS • akurasi kira-kira ${location.accuracy.toInt()} meter. Geser pin jika lokasi kejadian berbeda."
    }
    private fun setCoordinates(lat:Double,lon:Double){
        gotLocation=true
        binding.latInput.setText(String.format(Locale.US,"%.6f",lat))
        binding.lonInput.setText(String.format(Locale.US,"%.6f",lon))
    }
    private fun newPhotoFile():File{
        val dir=File(filesDir,"report_photos");dir.mkdirs()
        return File(dir,"foto_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
    }
    private fun importPhoto(uri:Uri){
        val mime=contentResolver.getType(uri).orEmpty()
        if(!mime.startsWith("image/")){AppUi.toast(this,"Hanya berkas gambar yang dapat dipilih");return}
        try{
            val file=newPhotoFile()
            var count=0L
            contentResolver.openInputStream(uri)?.use{src->
                FileOutputStream(file).use{dst->
                    val buf=ByteArray(8192)
                    while(true){val n=src.read(buf);if(n<0)break;count+=n
                        if(count>5_000_000L)break
                        dst.write(buf,0,n)
                    }
                }
            }
            val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
            android.graphics.BitmapFactory.decodeFile(file.absolutePath,bounds)
            if(count==0L||count>5_000_000L||bounds.outWidth<=0||bounds.outHeight<=0){
                file.delete();AppUi.toast(this,"Foto tidak valid atau ukurannya melebihi 5 MB")
            }else photos.add(file.name)
        }catch(error:Exception){AppUi.toast(this,"Gagal membaca gambar: ${error.localizedMessage}")}
    }
    private fun updatePhotos(){
        binding.photoContainer.removeAllViews()
        if(photos.isEmpty()){
            binding.photoContainer.addView(TextView(this).apply{text="Belum ada foto dipilih";textSize=12f;setTextColor(ContextCompat.getColor(this@ReportFormActivity,R.color.secondary))})
        }
        photos.toList().forEachIndexed {index,name->
            val line=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
            AppUi.renderPhoto(this,name)?.let{line.addView(it)}
            val remove=Button(this).apply{text="Hapus foto ${index+1}";setOnClickListener{
                val removed=photos.removeAt(index);File(filesDir,"report_photos/$removed").delete();updatePhotos()
            }}
            line.addView(remove);binding.photoContainer.addView(line)
        }
    }
    private fun review(){
        val desc=binding.descriptionInput.text?.toString()?.trim().orEmpty()
        if(desc.length<15){binding.descriptionLayout.error="Deskripsi minimal 15 karakter";return}
        val lat=binding.latInput.text?.toString()?.toDoubleOrNull()
        val lon=binding.lonInput.text?.toString()?.toDoubleOrNull()
        if(lat==null||lon==null||!FireRules.validCoordinates(lat,lon)){
            binding.latitudeLayout.error="Koordinat tidak valid";binding.longitudeLayout.error="Gunakan GPS/peta atau isi manual";return
        }
        val time=binding.timeInput.text?.toString().orEmpty()
        if(time.isBlank()){AppUi.toast(this,"Waktu pengamatan wajib diisi");return}
        val kind=binding.kindSpinner.selectedItem.toString()
        val candidate=FireRules.agencyCandidate(lat,lon,db.agencies())
        val suggestion=candidate?.name ?: "Belum ada wilayah contoh yang cocok (perlu pemeriksaan admin)"
        val message="Jenis: $kind\nWaktu: $time\nKoordinat: ${AppUi.formatCoords(lat,lon)}\nFoto: ${photos.size}\nRekomendasi wilayah SIMULASI: $suggestion\n\nLaporan hanya akan disimpan pada perangkat. Belum dikirim ke server/instansi resmi. Tidak perlu mendekati api untuk mencari bukti."
        MaterialAlertDialogBuilder(this).setTitle("Periksa laporan Anda").setMessage(message)
            .setNegativeButton("Perbaiki",null).setPositiveButton("Simpan lokal"){_,_->
                val u=db.getUser(getSharedPreferences("local_session",MODE_PRIVATE).getLong("user_id",-1))?:return@setPositiveButton
                try {
                    val id=db.createReport(u,kind,desc,binding.addressInput.text?.toString()?.trim().orEmpty(),time,lat,lon,photos)
                    AppUi.toast(this,"Laporan #$id tersimpan di perangkat, belum dikirim ke instansi")
                    AppUi.notifyLocal(this,id,"Laporan #$id tersimpan lokal","Status: Menunggu Verifikasi (simulasi)")
                    startActivity(Intent(this,ReportDetailActivity::class.java).putExtra("report_id",id))
                    finish()
                } catch(error:Exception){AppUi.toast(this,"Gagal menyimpan laporan: ${error.localizedMessage}")}
            }.show()
    }
}
