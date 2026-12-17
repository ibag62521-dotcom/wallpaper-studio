package com.wallpaperstudio
import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.LruCache
import org.json.JSONObject
import java.io.File
import java.util.UUID

class StudioStorage(private val context:Context){
 private val root=File(context.filesDir,"studio").apply{mkdirs()}
 private val photos=File(root,"photos").apply{mkdirs()}
 private val cache=object:LruCache<String,Bitmap>(64*1024*1024){override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount}
 fun importPhoto(uri:Uri):String{
 val key=UUID.randomUUID().toString()
 val dest=File(photos,key)
 try{context.contentResolver.openInputStream(uri)?.use{input->dest.outputStream().use{input.copyTo(it)}}?:error("사진 접근 실패")
 check(ImageDecoder.createSource(dest).let{src->ImageDecoder.decodeBitmap(src){d,info,_->d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE;d.setTargetSize(1,1)}}.let{it.recycle();true})
 return key
 }catch(e:Exception){dest.delete();throw e}
 }
 fun bitmap(key:String):Bitmap?{
 if(!key.matches(Regex("[a-f0-9-]{36}")))return null
 cache.get(key)?.let{return it}
 return try{ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(photos,key))){d,info,_->d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 val w=info.size.width;val h=info.size.height;val ratio=(1600f/maxOf(w,h)).coerceAtMost(1f)
 if(ratio<1f)d.setTargetSize((w*ratio).toInt().coerceAtLeast(1),(h*ratio).toInt().coerceAtLeast(1))
 }.also{cache.put(key,it)}}catch(e:Exception){null}
 }
 /** Decode from the preserved original, not the preview cache. Limit memory on low-RAM devices. */
 fun exportBitmap(key:String):Bitmap?{
 if(!key.matches(Regex("[a-f0-9-]{36}")))error("Invalid photo key")
 return ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(photos,key))){d,info,_->
 d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 val w=info.size.width;val h=info.size.height
 val maxPixels=(Runtime.getRuntime().maxMemory()/16L).coerceIn(2000000L,24000000L)
 val ratio=kotlin.math.sqrt(maxPixels.toDouble()/(w.toDouble()*h)).coerceAtMost(1.0)
 if(ratio<1.0)d.setTargetSize((w*ratio).toInt().coerceAtLeast(1),(h*ratio).toInt().coerceAtLeast(1))
 }
 }
 private fun file(name:String,template:Boolean):File{
 require(name.isNotBlank()&&name.length<=80&&name.none{it=='/'||it=='\\'||it.code<32}&&name!="."&&name!="..")
 return File(File(root,if(template)"templates" else "projects").apply{mkdirs()},name+".json")
 }
 fun save(name:String,project:StudioProject,template:Boolean=false){
 val target=file(name,template);val temp=File(target.parentFile,target.name+".tmp")
 val data=if(template)project.copy(layers=project.layers.map{it.copy(photo="")},backgroundPhoto="") else project
 temp.writeText(data.toJson().toString());check(temp.renameTo(target))
 }
 fun load(name:String,template:Boolean=false):StudioProject=projectFromJson(JSONObject(file(name,template).readText()))
 fun names(template:Boolean=false)=File(root,if(template)"templates" else "projects").listFiles()?.filter{it.extension=="json"}?.map{it.nameWithoutExtension}?.sorted()?:emptyList()
}
