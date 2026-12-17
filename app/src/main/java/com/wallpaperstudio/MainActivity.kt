package com.wallpaperstudio
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme{StudioEditor(onUpdate={checkUpdate()})}}}
 private fun checkUpdate(){
 val current=packageManager.getPackageInfo(packageName,0).longVersionCode
 Thread {
 try {
 val connection=URL("https://api.github.com/repos/ibag62521-dotcom/wallpaper-studio/releases/latest").openConnection() as HttpsURLConnection
 connection.connectTimeout=10000; connection.readTimeout=10000
 connection.setRequestProperty("Accept","application/vnd.github+json")
 connection.setRequestProperty("User-Agent","WallpaperStudio-Android")
 val latest=try {
 if(connection.responseCode==404) null
 else {
 check(connection.responseCode==200)
 JSONObject(connection.inputStream.bufferedReader().use{it.readText()}).getString("tag_name").removePrefix("v").toLong()
 }
 } finally { connection.disconnect() }
 runOnUiThread {
 if(isFinishing || isDestroyed) return@runOnUiThread
 if(latest==null) Toast.makeText(this@MainActivity,"아직 배포된 업데이트가 없습니다",Toast.LENGTH_SHORT).show()
 else if(latest<=current) Toast.makeText(this@MainActivity,"최신 버전입니다",Toast.LENGTH_SHORT).show()
 else android.app.AlertDialog.Builder(this).setTitle("새 버전이 있습니다").setMessage("버전 0."+latest+" 설치 파일을 열까요?").setPositiveButton("업데이트 받기"){_,_->startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/ibag62521-dotcom/wallpaper-studio/releases/tag/v"+latest)))}.setNegativeButton("나중에",null).show()
 }
 }catch(e:Exception){runOnUiThread{Toast.makeText(this@MainActivity,"업데이트 확인 실패",Toast.LENGTH_SHORT).show()}}
 }.start()
 }
}
