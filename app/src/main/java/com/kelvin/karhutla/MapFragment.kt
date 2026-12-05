package com.kelvin.karhutla

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.Fragment
import com.kelvin.karhutla.databinding.FragmentMapBinding
import org.json.JSONArray
import org.json.JSONObject

class MapFragment:Fragment(){
    private var _binding:FragmentMapBinding?=null
    private val binding get()=_binding!!
    private val db by lazy{FireDatabase(requireContext().applicationContext)}
    override fun onCreateView(inflater:LayoutInflater,parent:ViewGroup?,state:Bundle?):View {
        _binding=FragmentMapBinding.inflate(inflater,parent,false);return binding.root
    }
    override fun onViewCreated(view:View,state:Bundle?){
        super.onViewCreated(view,state)
        val web=binding.mapWebView
        web.settings.javaScriptEnabled=true
        web.settings.domStorageEnabled=false
        web.settings.allowFileAccess=true
        web.settings.allowContentAccess=false
        web.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView?,url:String?):Boolean = url?.startsWith("file:///android_asset/")!=true
            override fun onPageFinished(view:WebView?,url:String?){super.onPageFinished(view,url); if(_binding!=null)showMarkers()}
        }
        web.loadUrl("file:///android_asset/fire_map.html")
    }
    private fun showMarkers(){
        val r=db.visibleReports((requireActivity() as MainActivity).currentUser)
        val arr=JSONArray()
        r.forEach{item->arr.put(JSONObject().put("id",item.id).put("kind",item.kind).put("status",item.status).put("lat",item.latitude).put("lon",item.longitude))}
        binding.mapSummary.text="${r.size} titik laporan lokal • peta memerlukan koneksi internet"
        binding.mapWebView.evaluateJavascript("window.showReports && window.showReports(${arr});",null)
    }
    override fun onDestroyView(){
        _binding?.let { b ->
            b.mapWebView.stopLoading()
            (b.mapWebView.parent as? ViewGroup)?.removeView(b.mapWebView)
            b.mapWebView.removeAllViews()
            b.mapWebView.destroy()
        }
        _binding=null
        super.onDestroyView()
    }
}
