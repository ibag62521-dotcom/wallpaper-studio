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
 private val cache=object:LruCache<String,Bitmap>((Runtime.getRuntime().maxMemory()/12).coerceIn(8L*1024*1024,48L*1024*1024).toInt()){override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount}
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
 fun clearPreviewCache(){cache.evictAll()}
 fun exportBitmap(key:String,targetW:Float,targetH:Float,zoom:Float):Bitmap?{
 if(!key.matches(Regex("[a-f0-9-]{36}")))error("Invalid photo key")
 val file=File(photos,key)
 require(file.isFile){"원본 사진 파일이 없습니다"}
 val runtime=Runtime.getRuntime()
 var budget=((runtime.maxMemory()-(runtime.totalMemory()-runtime.freeMemory()))/3L/4L).coerceIn(1500000L,32000000L)
 repeat(3){
 try{
 return ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)){d,info,_->
 d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
 val w=info.size.width;val h=info.size.height
 val desired=(maxOf(targetW/w,targetH/h)*zoom*1.15f).coerceIn(.001f,1f)
 val memory=kotlin.math.sqrt(budget.toDouble()/(w.toDouble()*h))
 val ratio=minOf(desired.toDouble(),memory,1.0)
 if(ratio<1.0)d.setTargetSize(kotlin.math.ceil(w*ratio).toInt().coerceAtLeast(1),kotlin.math.ceil(h*ratio).toInt().coerceAtLeast(1))
 }
 }catch(e:OutOfMemoryError){budget=(budget/2).coerceAtLeast(250000L);if(it==2)throw java.io.IOException("메모리가 부족하여 원본 사진을 열 수 없습니다",e)}
 }
 error("사진 디코딩 실패")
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
 fun remove(name:String,template:Boolean)=file(name,template).delete()
 fun names(template:Boolean=false)=File(root,if(template)"templates" else "projects").listFiles()?.filter{it.extension=="json"}?.map{it.nameWithoutExtension}?.sorted()?:emptyList()
}

