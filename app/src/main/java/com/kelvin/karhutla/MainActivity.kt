package com.kelvin.karhutla

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.kelvin.karhutla.databinding.ActivityMainBinding

class MainActivity:AppCompatActivity() {
    private lateinit var binding:ActivityMainBinding
    private val db by lazy { FireDatabase(applicationContext) }
    lateinit var currentUser:User
        internal set
    private var currentTab=R.id.nav_home
    private val notifyPermission=registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState:Bundle?) {
        val id=getSharedPreferences("local_session",MODE_PRIVATE).getLong("user_id",-1)
        val user=db.getUser(id)
        if(user==null){
            super.onCreate(savedInstanceState)
            startActivity(Intent(this,AuthActivity::class.java))
            finish()
            return
        }
        currentUser=user
        super.onCreate(savedInstanceState)
        binding=ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.title="Siaga Karhutla"
        currentTab = savedInstanceState?.getInt("tab_id", R.id.nav_home) ?: R.id.nav_home
        binding.bottomNav.selectedItemId = currentTab
        binding.bottomNav.setOnItemSelectedListener { item ->
            currentTab=item.itemId
            showTab(currentTab)
            true
        }
        if (savedInstanceState == null) {
            showTab(currentTab)
        }
        if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    override fun onSaveInstanceState(outState:Bundle){outState.putInt("tab_id",currentTab);super.onSaveInstanceState(outState)}
    override fun onResume() {super.onResume();if(::currentUser.isInitialized)currentUser=db.getUser(currentUser.id)?:currentUser}
    private fun showTab(id:Int){
        val f:Fragment=when(id){
            R.id.nav_home->HomeFragment()
            R.id.nav_reports->ReportsFragment()
            R.id.nav_map->MapFragment()
            R.id.nav_updates->UpdatesFragment()
            else->ProfileFragment()
        }
        binding.toolbar.title=when(id){
            R.id.nav_home->"Beranda"
            R.id.nav_reports->"Laporan"
            R.id.nav_map->"Peta Kejadian"
            R.id.nav_updates->"Aktivitas"
            else->"Akun"
        }
        supportFragmentManager.beginTransaction().replace(R.id.fragmentContainer,f).commit()
    }
    fun navigate(id:Int){binding.bottomNav.selectedItemId=id}
    fun openReport(){startActivity(Intent(this,ReportFormActivity::class.java))}
    fun openDetail(reportId:Long){startActivity(Intent(this,ReportDetailActivity::class.java).putExtra("report_id",reportId))}
    fun openBnpbWeb(){startActivity(Intent(this,BnpbWebActivity::class.java))}
    fun logout(){getSharedPreferences("local_session",MODE_PRIVATE).edit().clear().apply();startActivity(Intent(this,AuthActivity::class.java));finish()}
}
