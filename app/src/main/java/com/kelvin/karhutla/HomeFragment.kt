package com.kelvin.karhutla

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.kelvin.karhutla.databinding.FragmentHomeBinding

class HomeFragment:Fragment() {
    private var _binding:FragmentHomeBinding?=null
    private val binding get()=_binding!!
    private val db by lazy {FireDatabase(requireContext().applicationContext)}
    override fun onCreateView(inflater:LayoutInflater,parent:ViewGroup?,state:Bundle?):View {
        _binding=FragmentHomeBinding.inflate(inflater,parent,false);return binding.root
    }
    override fun onViewCreated(view:View,state:Bundle?){
        super.onViewCreated(view,state)
        val a=requireActivity() as MainActivity
        binding.heroReportButton.visibility=if(a.currentUser.role=="Masyarakat")View.VISIBLE else View.GONE
        binding.heroReportButton.setOnClickListener { a.openReport() }
        binding.bnpbCard.setOnClickListener { a.openBnpbWeb() }
        binding.heroWelcome.text=when(a.currentUser.role){
            "Admin" -> "Tinjau laporan dan koordinasikan penugasan."
            "Petugas" -> "Periksa tugas dan catat perkembangan lapangan."
            else -> "Keselamatan dimulai dari informasi awal."
        }
        binding.heroWelcome.alpha=0f
        binding.heroWelcome.animate().alpha(1f).setDuration(320).start()
        refresh()
    }
    override fun onResume(){super.onResume();if(_binding!=null)refresh()}
    private fun stat(cardId:Int,value:Int,label:String){
        val card=binding.root.findViewById<View>(cardId) ?: return
        card.findViewById<TextView>(R.id.statValue)?.text=value.toString()
        card.findViewById<TextView>(R.id.statLabel)?.text=label
    }
    private fun refresh(){
        val a=requireActivity() as MainActivity
        val list=db.visibleReports(a.currentUser)
        stat(R.id.statIncoming,list.count{it.status==FireRules.PENDING},"Menunggu")
        stat(R.id.statVerified,list.count{it.status==FireRules.VERIFIED || it.status==FireRules.ASSIGNED},"Terverifikasi / tugas")
        stat(R.id.statProgress,list.count{it.status==FireRules.IN_PROGRESS},"Dalam penanganan")
        stat(R.id.statFinished,list.count{it.status==FireRules.DONE},"Selesai")
        binding.latestList.removeAllViews()
        binding.emptyHome.visibility=if(list.isEmpty())View.VISIBLE else View.GONE
        list.take(3).forEach { r ->
            binding.latestList.addView(AppUi.makeEventCard(requireContext(),"${r.kind}  •  #${r.id}","${r.status} | ${r.createdAt}") {a.openDetail(r.id)})
        }
    }
    override fun onDestroyView(){_binding=null;super.onDestroyView()}
}
