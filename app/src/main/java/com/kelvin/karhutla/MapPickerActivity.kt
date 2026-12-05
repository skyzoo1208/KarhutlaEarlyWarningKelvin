package com.kelvin.karhutla

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.kelvin.karhutla.databinding.ActivityMapPickerBinding
import java.util.Locale

class MapPickerActivity:AppCompatActivity(){
    private lateinit var binding:ActivityMapPickerBinding
    private var lat:Double?=null
    private var lon:Double?=null
    private var touched=false
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        binding=ActivityMapPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener{finish()}
        lat=intent.takeIf{it.hasExtra("lat") }?.getDoubleExtra("lat",0.0)
        lon=intent.takeIf{it.hasExtra("lon") }?.getDoubleExtra("lon",0.0)
        val viewOnly=intent.getBooleanExtra("read_only",false)
        binding.chooseButton.isEnabled=viewOnly
        if(viewOnly){binding.chooseButton.text="Kembali ke detail";binding.selectedCoords.text="Titik laporan: ${AppUi.formatCoords(lat?:5.18,lon?:97.14)}"}
        binding.chooseButton.setOnClickListener{
            if(viewOnly){finish();return@setOnClickListener}
            if(!touched)return@setOnClickListener
            val a=lat?:return@setOnClickListener
            val b=lon?:return@setOnClickListener
            setResult(RESULT_OK,Intent().putExtra("lat",a).putExtra("lon",b));finish()
        }
        binding.mapWeb.settings.javaScriptEnabled=true
        binding.mapWeb.settings.allowFileAccess=true
        binding.mapWeb.settings.allowContentAccess=false
        binding.mapWeb.addJavascriptInterface(object {
            @JavascriptInterface fun onPointSelected(sLat:String,sLon:String){
                val x=sLat.toDoubleOrNull();val y=sLon.toDoubleOrNull()
                if(!viewOnly && x!=null&&y!=null&&FireRules.validCoordinates(x,y))runOnUiThread{
                    lat=x;lon=y;touched=true;binding.chooseButton.isEnabled=true
                    binding.selectedCoords.text="Titik dipilih: ${AppUi.formatCoords(x,y)}"
                }
            }
        },"AndroidPicker")
        binding.mapWeb.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView?,url:String?):Boolean = url?.startsWith("file:///android_asset/")!=true
            override fun onPageFinished(view:WebView?,url:String?){
                super.onPageFinished(view,url)
                val a=lat?:5.18;val b=lon?:97.14
                binding.mapWeb.evaluateJavascript(String.format(Locale.US,"window.configurePicker && window.configurePicker(%.7f,%.7f);",a,b),null)
            }
        }
        binding.mapWeb.loadUrl("file:///android_asset/fire_map.html")
    }
    override fun onDestroy(){
        binding.mapWeb.removeJavascriptInterface("AndroidPicker")
        binding.mapWeb.stopLoading()
        (binding.mapWeb.parent as? ViewGroup)?.removeView(binding.mapWeb)
        binding.mapWeb.destroy()
        super.onDestroy()
    }
}
