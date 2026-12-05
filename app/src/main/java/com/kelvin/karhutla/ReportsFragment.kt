package com.kelvin.karhutla

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.kelvin.karhutla.databinding.FragmentReportsBinding

class ReportsFragment:Fragment() {
    private var _binding:FragmentReportsBinding?=null
    private val binding get()=_binding!!
    private val db by lazy {FireDatabase(requireContext().applicationContext)}
    private lateinit var adapter:ReportAdapter
    override fun onCreateView(inflater:LayoutInflater,parent:ViewGroup?,state:Bundle?):View {
        _binding=FragmentReportsBinding.inflate(inflater,parent,false);return binding.root
    }
    override fun onViewCreated(view:View,state:Bundle?){
        super.onViewCreated(view,state)
        val activity=requireActivity() as MainActivity
        adapter=ReportAdapter{activity.openDetail(it.id)}
        binding.recycler.layoutManager=LinearLayoutManager(requireContext())
        binding.recycler.adapter=adapter
        binding.addReportFab.visibility=if(activity.currentUser.role=="Masyarakat")View.VISIBLE else View.GONE
        binding.addReportFab.setOnClickListener{activity.openReport()}
        binding.reportCaption.text=when(activity.currentUser.role){
            "Admin"->"Semua laporan pada perangkat ini • hanya simulasi"
            "Petugas"->"Laporan yang ditugaskan kepada akun petugas"
            else->"Laporan yang Anda buat dan riwayat statusnya"
        }
        binding.filterGroup.setOnCheckedStateChangeListener{ _,_ ->refresh() }
        binding.searchInput.addTextChangedListener(object: TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refresh() }
            override fun afterTextChanged(s: Editable?) {}
        })
        refresh()
    }
    override fun onResume(){super.onResume();if(_binding!=null)refresh()}
    private fun refresh(){
        if(!::adapter.isInitialized)return
        val visible=db.visibleReports((requireActivity() as MainActivity).currentUser)
        val status=binding.filterGroup.checkedChipId
        val q=binding.searchInput.text?.toString()?.trim()?.lowercase().orEmpty()
        val filtered=visible.filter {r->
            val matchesStatus=when(status){
                R.id.chipPending->r.status==FireRules.PENDING
                R.id.chipActive->r.status in listOf(FireRules.VERIFIED,FireRules.ASSIGNED,FireRules.IN_PROGRESS)
                R.id.chipDone->r.status==FireRules.DONE
                else->true
            }
            val matchesQuery=q.isEmpty() ||
                r.kind.lowercase().contains(q) ||
                r.description.lowercase().contains(q) ||
                r.address.lowercase().contains(q) ||
                r.reporterName.lowercase().contains(q) ||
                "#${r.id}".contains(q)
            matchesStatus && matchesQuery
        }
        adapter.submit(filtered)
        binding.emptyState.visibility=if(filtered.isEmpty())View.VISIBLE else View.GONE
    }
    override fun onDestroyView(){binding.recycler.adapter=null;_binding=null;super.onDestroyView()}
}
