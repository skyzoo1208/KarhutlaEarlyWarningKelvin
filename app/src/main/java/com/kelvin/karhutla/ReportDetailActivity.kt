package com.kelvin.karhutla

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelvin.karhutla.databinding.ActivityReportDetailBinding

class ReportDetailActivity:AppCompatActivity(){
    private lateinit var binding:ActivityReportDetailBinding
    private val db by lazy {FireDatabase(applicationContext)}
    private var reportId=-1L
    private lateinit var user:User
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        user = SessionGate.current(this, db) ?: run {
            finish()
            return
        }
        reportId=intent.getLongExtra("report_id",-1)
        if(db.report(reportId,user)==null){AppUi.toast(this,"Akses laporan ditolak atau laporan tidak tersedia");finish();return}
        binding=ActivityReportDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener{finish()}
        binding.showLocationButton.setOnClickListener{
            val r=db.report(reportId,user)?:return@setOnClickListener
            startActivity(Intent(this,MapPickerActivity::class.java).putExtra("lat",r.latitude).putExtra("lon",r.longitude).putExtra("read_only",true))
        }
        binding.actionButton.setOnClickListener{showActions()}
        binding.deleteButton.setOnClickListener{confirmDelete()}
        binding.editButton.setOnClickListener {
            showEditDialog()
        }
        refresh()
    }
    override fun onResume(){super.onResume();if(::binding.isInitialized)refresh()}
    private fun refresh(){
        val r=db.report(reportId,user) ?: run{finish();return}
        binding.reportNumber.text="LAPORAN #${r.id} • PROTOTIPE LOKAL"
        binding.kindTitle.text=r.kind
        binding.statusBadge.text=r.status
        val color=AppUi.statusColor(r.status)
        binding.statusBadge.background?.mutate()?.setTint(ContextCompat.getColor(this,color.first))
        binding.statusBadge.setTextColor(ContextCompat.getColor(this,color.second))
        binding.reportDescription.text=r.description
        binding.reportMeta.text="Pelapor: ${r.reporterName}\nWaktu pengamatan: ${r.observedAt}\nDisimpan: ${r.createdAt}\nKoordinat: ${AppUi.formatCoords(r.latitude,r.longitude)}\nAlamat: ${r.address.ifBlank {"Tidak ditambahkan"}}"
        binding.photoList.removeAllViews()
        val photos=db.photos(reportId,user)
        if(photos.isEmpty())binding.photoList.addView(TextView(this).apply{text="Tidak ada foto dilampirkan";setTextColor(ContextCompat.getColor(this@ReportDetailActivity,R.color.secondary))})
        else photos.forEach { f ->AppUi.renderPhoto(this,f)?.let{binding.photoList.addView(it)} }
        val assigned=db.assignment(reportId,user)
        val suggested=db.agencies().firstOrNull{it.id==r.suggestedAgencyId}
        binding.assignmentInfo.text=when {
            assigned!=null -> {
                val agency=db.agencies().firstOrNull{it.id==assigned.agencyId}
                "Penugasan DEMO tercatat\nInstansi: ${agency?.name?:"Area simulasi"}\nPetugas ID: ${assigned.officerId}\nAdmin ID: ${assigned.adminId}\nTanggal: ${assigned.date}\nCatatan: ${assigned.note}"
            }
            suggested!=null -> "Rekomendasi wilayah berdasarkan poligon contoh: ${suggested.name}. Belum ada penugasan; admin simulasi harus melakukan verifikasi dan memilih petugas."
            else -> "Belum cocok dengan poligon area DEMO. Laporan menunggu pemeriksaan/escalasi admin; tidak ada instansi nyata yang diberi tahu."
        }
        binding.timeline.removeAllViews()
        db.history(reportId,user).reversed().forEach{event->
            binding.timeline.addView(AppUi.makeEventCard(this,event.status,"${event.date} • ${event.author}\n${event.note}"))
        }
        val actionable=(user.role=="Admin" && r.status in listOf(FireRules.PENDING,FireRules.VERIFIED)) ||
            (user.role=="Petugas" && r.status in listOf(FireRules.ASSIGNED,FireRules.IN_PROGRESS))
        binding.actionButton.visibility=if(actionable)View.VISIBLE else View.GONE
        binding.actionButton.text=when{
            user.role=="Admin" && r.status==FireRules.PENDING -> "Verifikasi / Tolak"
            user.role=="Admin" && r.status==FireRules.VERIFIED -> "Tugaskan / Tandai tidak valid"
            else -> "Perbarui status penanganan"
        }
        val canDelete = user.role == "Admin" || (user.role == "Masyarakat" && r.reporterId == user.id)
        binding.deleteButton.visibility = if (canDelete) View.VISIBLE else View.GONE

        val canEdit =
            user.role == "Masyarakat" &&
            r.reporterId == user.id &&
            r.status == FireRules.PENDING

        binding.editButton.visibility =
            if (canEdit) View.VISIBLE else View.GONE
    }
    private fun showEditDialog() {

        val report = db.report(reportId, user) ?: return

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                AppUi.dp(this@ReportDetailActivity, 20),
                AppUi.dp(this@ReportDetailActivity, 12),
                AppUi.dp(this@ReportDetailActivity, 20),
                AppUi.dp(this@ReportDetailActivity, 4)
            )
        }

        val description = EditText(this).apply {
            hint = getString(R.string.edit_description)
            setText(report.description)

            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE

            minLines = 3
            maxLines = 6
        }

        val address = EditText(this).apply {
            hint = getString(R.string.edit_address)
            setText(report.address)
            setSingleLine(true)
        }

        container.addView(description)
        container.addView(address)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.edit_report_title)
            .setView(container)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save, null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                val newDescription =
                    description.text.toString().trim()

                val newAddress =
                    address.text.toString().trim()

                if (newDescription.length < 15) {
                    description.error =
                        getString(R.string.edit_minimum)

                    description.requestFocus()
                    return@setOnClickListener
                }

                val success = db.updateReportDetails(
                    user = user,
                    id = reportId,
                    description = newDescription,
                    address = newAddress
                )

                if (success) {
                    AppUi.toast(
                        this,
                        getString(R.string.edit_success)
                    )

                    dialog.dismiss()
                    refresh()

                } else {
                    AppUi.toast(
                        this,
                        getString(R.string.edit_failed)
                    )
                }
            }
        }

        dialog.show()
    }
    private fun confirmDelete(){
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.delete_report_confirm_title))
            .setMessage(getString(R.string.delete_report_confirm_msg))
            .setNegativeButton(getString(R.string.go_back), null)
            .setPositiveButton(getString(R.string.delete_report)) { _, _ ->
                if (db.deleteReport(user, reportId)) {
                    AppUi.toast(this, getString(R.string.delete_report_success))
                    finish()
                } else {
                    AppUi.toast(this, "Gagal menghapus laporan")
                }
            }.show()
    }
    private fun showActions(){
        val report=db.report(reportId,user)?:return
        val actions=when {
            user.role=="Admin" && report.status==FireRules.PENDING -> listOf("Verifikasi laporan", "Tandai tidak valid / duplikat")
            user.role=="Admin" && report.status==FireRules.VERIFIED -> listOf("Buat penugasan simulasi", "Tandai tidak valid / duplikat")
            user.role=="Petugas" && report.status==FireRules.ASSIGNED -> listOf("Mulai penanganan", "Tandai tidak valid / duplikat")
            user.role=="Petugas" && report.status==FireRules.IN_PROGRESS -> listOf("Selesaikan penanganan", "Tandai tidak valid / duplikat")
            else -> emptyList()
        }
        if(actions.isEmpty())return
        MaterialAlertDialogBuilder(this).setTitle("Tindak lanjut (simulasi)")
            .setItems(actions.toTypedArray()){_,index->
                if(actions[index].startsWith("Buat penugasan"))assignDialog()
                else {
                    val next=if(index==1)FireRules.INVALID else when(report.status){
                        FireRules.PENDING->FireRules.VERIFIED
                        FireRules.ASSIGNED->FireRules.IN_PROGRESS
                        FireRules.IN_PROGRESS->FireRules.DONE
                        else->FireRules.INVALID
                    }
                    updateDialog(next)
                }
            }.show()
    }
    private fun updateDialog(next:String){
        val input=EditText(this).apply{hint="Catatan / alasan perubahan";minLines=2;maxLines=4;setPadding(AppUi.dp(this@ReportDetailActivity,16),AppUi.dp(this@ReportDetailActivity,10),AppUi.dp(this@ReportDetailActivity,16),AppUi.dp(this@ReportDetailActivity,10))}
        val dialog=MaterialAlertDialogBuilder(this).setTitle("Ubah ke: $next").setMessage(if(next==FireRules.INVALID)"Alasan wajib diisi dan akan dicatat pada riwayat." else "Perubahan ini hanya berlaku pada perangkat demo.")
            .setView(input).setNegativeButton("Batal",null).setPositiveButton("Simpan",null).create()
        dialog.setOnShowListener{
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                val note=input.text.toString().trim()
                if(next==FireRules.INVALID && note.isBlank()){input.error="Alasan wajib diisi";return@setOnClickListener}
                if(db.updateStatus(user,reportId,next,note)){
                    AppUi.notifyLocal(this,reportId,"Status laporan #$reportId",next)
                    AppUi.toast(this,"Status simulasi tersimpan")
                    dialog.dismiss();refresh()
                }else AppUi.toast(this,"Status tidak dapat diperbarui; periksa urutan proses")
            }
        }
        dialog.show()
    }
    private fun assignDialog(){
        val agencies=db.agencies()
        val officers=db.officers()
        if(agencies.isEmpty() || officers.isEmpty()){AppUi.toast(this,"Belum ada instansi atau akun petugas simulasi");return}
        val report=db.report(reportId,user)?:return
        val initial=agencies.indexOfFirst{it.id==report.suggestedAgencyId}.coerceAtLeast(0)
        var selected=initial
        MaterialAlertDialogBuilder(this).setTitle("Pilih instansi simulasi")
            .setMessage("Kandidat disarankan berdasarkan wilayah area uji; pastikan kewenangan resmi sebelum penggunaan nyata.")
            .setSingleChoiceItems(agencies.map{it.name}.toTypedArray(),initial){_,which->selected=which}
            .setNegativeButton("Batal",null).setPositiveButton("Lanjut") {_,_->
                val chosen=agencies[selected]
                var staffIndex=0
                MaterialAlertDialogBuilder(this).setTitle("Pilih petugas demo")
                    .setSingleChoiceItems(officers.map{it.name}.toTypedArray(),0){_,which->staffIndex=which}
                    .setNegativeButton("Batal",null).setPositiveButton("Lanjut"){_,_->
                        val officer=officers[staffIndex]
                        val input=EditText(this).apply{hint="Catatan penugasan";setText("Penugasan pada posko simulasi (bukan resmi)")}
                        MaterialAlertDialogBuilder(this).setTitle("Tugaskan ke ${chosen.name}")
                            .setMessage("Petugas demo: ${officer.name}. Penugasan dicatat untuk uji alur, bukan dikirim ke instansi.")
                            .setView(input).setNegativeButton("Batal",null)
                            .setPositiveButton("Konfirmasi") {_,_->
                                if(db.assign(user,reportId,chosen.id,officer,input.text.toString().trim())){
                                    AppUi.notifyLocal(this,reportId,"Penugasan simulasi #$reportId",chosen.name)
                                    AppUi.toast(this,"Penugasan lokal berhasil dicatat");refresh()
                                } else AppUi.toast(this,"Gagal membuat penugasan")
                            }.show()
                    }.show()
            }.show()
    }
}
