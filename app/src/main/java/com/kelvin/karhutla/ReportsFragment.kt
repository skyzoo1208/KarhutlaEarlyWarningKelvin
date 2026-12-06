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
import java.util.concurrent.Executors

class ReportsFragment:Fragment() {
    private var _binding:FragmentReportsBinding?=null
    private val binding get()=_binding!!
    private val db by lazy {FireDatabase(requireContext().applicationContext)}
    private lateinit var adapter:ReportAdapter
    private val loader = Executors.newSingleThreadExecutor()
    private var requestNumber = 0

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
        binding.errorState.setOnClickListener {
            refresh()
        }
        refresh()
    }
    override fun onResume(){super.onResume();if(_binding!=null)refresh()}

    private fun refresh() {

        if (!::adapter.isInitialized || _binding == null) {
            return
        }

        val user =
            (requireActivity() as MainActivity).currentUser

        val status = binding.filterGroup.checkedChipId

        val query = binding.searchInput.text
            ?.toString()?.trim()?.lowercase().orEmpty()

        val currentRequest = ++requestNumber

        binding.loadingState.visibility = View.VISIBLE
        binding.errorState.visibility = View.GONE
        binding.emptyState.visibility = View.GONE

        val database = db

        loader.execute {

            val result = runCatching {
                database.visibleReports(user)
            }

            activity?.runOnUiThread {

                if (
                    _binding == null ||
                    currentRequest != requestNumber
                ) {
                    return@runOnUiThread
                }

                binding.loadingState.visibility = View.GONE

                result.onSuccess { reports ->

                    val filtered = reports.filter { report ->

                        val matchesStatus = when (status) {

                            R.id.chipPending ->
                                report.status == FireRules.PENDING

                            R.id.chipActive ->
                                report.status in listOf(
                                    FireRules.VERIFIED,
                                    FireRules.ASSIGNED,
                                    FireRules.IN_PROGRESS
                                )

                            R.id.chipDone ->
                                report.status == FireRules.DONE

                            else -> true
                        }

                        val matchesQuery =
                            query.isEmpty() ||
                            report.kind.lowercase().contains(query) ||
                            report.description.lowercase().contains(query) ||
                            report.address.lowercase().contains(query) ||
                            report.reporterName.lowercase().contains(query) ||
                            "#${report.id}".contains(query)

                        matchesStatus && matchesQuery
                    }

                    adapter.submit(filtered)

                    binding.emptyState.visibility =
                        if (filtered.isEmpty()) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                }

                result.onFailure {

                    adapter.submit(emptyList())

                    binding.emptyState.visibility = View.GONE
                    binding.errorState.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onDestroyView(){
        requestNumber++
        binding.recycler.adapter=null
        _binding=null
        super.onDestroyView()
    }

    override fun onDestroy() {
        loader.shutdownNow()
        super.onDestroy()
    }
}
