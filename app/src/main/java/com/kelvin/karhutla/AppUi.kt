package com.kelvin.karhutla

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import java.io.File
import java.util.Locale

object AppUi {
    fun toast(c:Context,message:String) = Toast.makeText(c,message,Toast.LENGTH_LONG).show()
    fun formatCoords(lat:Double,lon:Double):String = String.format(Locale.US,"%.5f, %.5f",lat,lon)
    fun makeEventCard(context:Context,title:String,detail:String,onClick:(()->Unit)?=null):View {
        val density=context.resources.displayMetrics.density
        fun px(dp:Int)=(dp*density).toInt()
        val card=MaterialCardView(context).apply {
            radius=px(19).toFloat()
            cardElevation=px(2).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(context,R.color.glass))
            strokeWidth=px(1)
            strokeColor=ContextCompat.getColor(context,R.color.glass_edge)
            val params=LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)
            params.bottomMargin=px(10)
            layoutParams=params
        }
        val content=LinearLayout(context).apply {orientation=LinearLayout.VERTICAL;setPadding(px(16),px(13),px(16),px(13))}
        val top=TextView(context).apply { text=title;textSize=15f;setTextColor(ContextCompat.getColor(context,R.color.ink));setTypeface(null,1) }
        val bottom=TextView(context).apply { text=detail;textSize=12f;setTextColor(ContextCompat.getColor(context,R.color.secondary));setPadding(0,px(6),0,0) }
        content.addView(top);content.addView(bottom);card.addView(content)
        if(onClick!=null){card.isClickable=true;card.isFocusable=true;card.setOnClickListener{onClick()}}
        return card
    }
    fun statusColor(status:String):Pair<Int,Int> = when(status) {
        FireRules.INVALID -> R.color.danger_container to R.color.danger
        FireRules.PENDING -> R.color.amber_container to R.color.amber
        FireRules.DONE -> R.color.success_container to R.color.success
        else -> R.color.primary_light to R.color.primary
    }
    fun notifyLocal(context:Context,reportId:Long,title:String,detail:String) {
        val granted=Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context,android.Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
        if(!granted)return
        val intent=Intent(context,ReportDetailActivity::class.java).putExtra("report_id",reportId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending=PendingIntent.getActivity(context,reportId.toInt(),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=NotificationCompat.Builder(context,"status_demo")
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle("SIMULASI • $title")
            .setContentText(detail)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(reportId.toInt(),notification)
    }
    fun renderPhoto(context:Context,fileName:String):View? {
        val safeName=File(fileName).name
        val file=File(context.filesDir,"report_photos/$safeName")
        if(!file.exists())return null
        val image=android.widget.ImageView(context)
        image.layoutParams=LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,dp(context,160)).apply{bottomMargin=dp(context,9)}
        image.scaleType=android.widget.ImageView.ScaleType.CENTER_CROP
        image.contentDescription="Foto bukti pelaporan lokal"
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeFile(file.absolutePath,bounds)
        var sample=1
        while(bounds.outWidth/sample>1024 || bounds.outHeight/sample>1024) sample*=2
        val imageOptions=BitmapFactory.Options().apply{inSampleSize=sample.coerceAtLeast(1)}
        image.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath,imageOptions))
        return image
    }
    fun dp(context:Context,value:Int)=(value*context.resources.displayMetrics.density).toInt()
}
