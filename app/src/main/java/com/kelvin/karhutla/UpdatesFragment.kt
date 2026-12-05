package com.kelvin.karhutla

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.kelvin.karhutla.databinding.FragmentUpdatesBinding

class UpdatesFragment:Fragment(){
    private var _binding:FragmentUpdatesBinding?=null
    private val binding get()=_binding!!
    private val db by lazy{FireDatabase(requireContext().applicationContext)}
    override fun onCreateView(inflater:LayoutInflater,parent:ViewGroup?,state:Bundle?):View{
        _binding=FragmentUpdatesBinding.inflate(inflater,parent,false);return binding.root
    }
    override fun onViewCreated(view:View,state:Bundle?){super.onViewCreated(view,state);refresh()}
    override fun onResume(){super.onResume();if(_binding!=null)refresh()}
    private fun refresh(){
        val events=db.feed((requireActivity() as MainActivity).currentUser)
        binding.updatesContainer.removeAllViews()
        if(events.isEmpty()) binding.updatesContainer.addView(AppUi.makeEventCard(requireContext(),"Belum ada aktivitas","Status baru akan muncul setelah laporan atau penugasan simulasi dibuat."))
        for(event in events.take(50)){
            binding.updatesContainer.addView(AppUi.makeEventCard(requireContext(),"#${event.reportId}  ${event.status}","${event.date} • ${event.author}\n${event.note}") {
                (requireActivity() as MainActivity).openDetail(event.reportId)
            })
        }
    }
    override fun onDestroyView(){_binding=null;super.onDestroyView()}
}
