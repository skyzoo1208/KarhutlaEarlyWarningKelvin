package com.kelvin.karhutla

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kelvin.karhutla.databinding.FragmentProfileBinding

class ProfileFragment:Fragment(){
    private var _binding:FragmentProfileBinding?=null
    private val binding get()=_binding!!
    private val db by lazy{FireDatabase(requireContext().applicationContext)}
    override fun onCreateView(inflater:LayoutInflater,parent:ViewGroup?,state:Bundle?):View{
        _binding=FragmentProfileBinding.inflate(inflater,parent,false);return binding.root
    }
    override fun onViewCreated(view:View,state:Bundle?){
        super.onViewCreated(view,state)
        val a=requireActivity() as MainActivity
        refresh()
        binding.manageAgenciesButton.visibility=if(a.currentUser.role=="Admin")View.VISIBLE else View.GONE
        binding.manageAgenciesButton.setOnClickListener{startActivity(Intent(requireContext(),AgencyActivity::class.java))}
        binding.bnpbWebButton.setOnClickListener{a.openBnpbWeb()}
        binding.signOutButton.setOnClickListener{
            MaterialAlertDialogBuilder(requireContext()).setTitle("Keluar dari akun?").setMessage("Sesi lokal akan ditutup. Laporan simulasi tetap tersimpan pada perangkat.")
                .setNegativeButton("Batal",null).setPositiveButton("Keluar"){_,_->a.logout()}.show()
        }
        binding.themeButton.setOnClickListener {
            val p=requireContext().getSharedPreferences("appearance",android.content.Context.MODE_PRIVATE)
            val next=!p.getBoolean("dark",false)
            p.edit().putBoolean("dark",next).apply()
            AppCompatDelegate.setDefaultNightMode(if(next)AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
        binding.editProfileButton.setOnClickListener{showEditProfile()}
    }
    private fun refresh(){
        val u=(requireActivity() as MainActivity).currentUser
        binding.profileName.text=u.name
        binding.profileRole.text="${u.role} • Akun simulasi lokal"
        binding.profileEmail.text="${u.email}\n${u.phone.ifBlank { "Nomor telepon belum diatur" }}"
    }
    private fun showEditProfile(){
        val u=(requireActivity() as MainActivity).currentUser
        val lay=LinearLayout(requireContext()).apply{orientation=LinearLayout.VERTICAL;setPadding(AppUi.dp(context,20),AppUi.dp(context,12),AppUi.dp(context,20),0)}
        val name=EditText(requireContext()).apply{hint="Nama lengkap";setText(u.name);setSingleLine(true)}
        val phone=EditText(requireContext()).apply{hint="Nomor telepon";setText(u.phone);inputType=android.text.InputType.TYPE_CLASS_PHONE;setSingleLine(true)}
        lay.addView(name);lay.addView(phone)
        MaterialAlertDialogBuilder(requireContext()).setTitle("Ubah profil lokal").setView(lay)
            .setNegativeButton("Batal",null).setPositiveButton("Simpan"){_,_->
                val newName=name.text.toString().trim()
                if(newName.length<2)AppUi.toast(requireContext(),"Nama minimal 2 karakter")
                else {
                    db.updateProfile(u,newName,phone.text.toString().trim())
                    (requireActivity() as MainActivity).currentUser=db.getUser(u.id)?:u
                    refresh()
                }
            }.show()
    }
    override fun onDestroyView(){_binding=null;super.onDestroyView()}
}
