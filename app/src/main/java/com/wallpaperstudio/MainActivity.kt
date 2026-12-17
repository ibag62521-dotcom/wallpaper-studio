package com.wallpaperstudio
import android.os.Bundle
import android.graphics.*
import android.content.ContentValues
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import kotlin.math.max

data class Panel(val points: List<Pair<Float,Float>>, val photo: Bitmap?=null, val zoom:Float=1f, val x:Float=0f, val y:Float=0f, val angle:Float=0f)
fun polygon(vararg xy: Int): Panel = Panel(xy.toList().chunked(2).map { it[0]/100f to it[1]/217f })
fun layout(kind:Int):List<Panel> = when(kind){
0 -> (0..3).map { i -> polygon(5,25+i*39,95,25+i*39,95,61+i*39,5,61+i*39) }
1 -> listOf(polygon(5,25,49,25,49,100,5,100),polygon(51,25,95,25,95,100,51,100),polygon(5,102,49,102,49,178,5,178),polygon(51,102,95,102,95,178,51,178))
else -> listOf(polygon(5,38,44,32,54,103,5,109),polygon(46,32,95,25,95,97,56,103),polygon(5,111,49,105,37,174,5,178),polygon(51,105,95,99,95,169,39,174))
}
fun render(panels:List<Panel>, width:Int, height:Int):Bitmap {
 val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
 val canvas=Canvas(bitmap); canvas.drawColor(0xffeeecec.toInt())
 val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 for(p in panels){
 val path=Path(); p.points.forEachIndexed { i,pt -> if(i==0)path.moveTo(pt.first*width,pt.second*height) else path.lineTo(pt.first*width,pt.second*height) };path.close()
 val bounds=RectF();path.computeBounds(bounds,true)
 canvas.save();canvas.clipPath(path);canvas.drawColor(Color.WHITE)
 p.photo?.let { b -> val scale=max(bounds.width()/b.width,bounds.height()/b.height)*p.zoom
 canvas.translate(bounds.centerX()+p.x*width,bounds.centerY()+p.y*height);canvas.rotate(p.angle);canvas.scale(scale,scale);canvas.drawBitmap(b,-b.width/2f,-b.height/2f,paint) }
 canvas.restore();paint.color=Color.BLACK;paint.style=Paint.Style.STROKE;paint.strokeWidth=width/300f;canvas.drawPath(path,paint);paint.style=Paint.Style.FILL
 }
 return bitmap
}
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme{Editor()}}}
 @Composable fun Editor(){
 var panels by remember { mutableStateOf(layout(2)) };var selected by remember{mutableIntStateOf(0)}
 val undo=remember{mutableStateListOf<List<Panel>>()};val redo=remember{mutableStateListOf<List<Panel>>()}
 fun change(next:List<Panel>){undo.add(panels);if(undo.size>30)undo.removeAt(0);redo.clear();panels=next}
 fun edit(p:Panel){change(panels.mapIndexed{i,old->if(i==selected)p else old})}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
 if(uri!=null)try{val b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)){d,_,_->d.allocator=ImageDecoder.ALLOCATOR_SOFTWARE};edit(panels[selected].copy(photo=b))}catch(e:Exception){Toast.makeText(this,"사진 불러오기 실패",Toast.LENGTH_SHORT).show()}
 }
 val preview=remember(panels){render(panels,360,780).asImageBitmap()}
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)){
 Text("Wallpaper Studio",style=MaterialTheme.typography.headlineSmall)
 Image(preview,null,Modifier.fillMaxWidth().height(400.dp))
 Row{ listOf("세로 4컷","격자","사선").forEachIndexed{i,n->TextButton(onClick={change(layout(i));selected=0}){Text(n)}} }
 Row{panels.forEachIndexed{i,_->FilterChip(selected==i,{selected=i},{Text("컷 "+(i+1))})}}
 Row{Button(onClick={picker.launch("image/*")}){Text("사진 추가·교체")};TextButton(onClick={edit(panels[selected].copy(photo=null))}){Text("삭제")}}
 val p=panels[selected]
 Text("확대");Slider(p.zoom,{edit(p.copy(zoom=it))},valueRange=0.5f..3f)
 Text("가로 위치");Slider(p.x,{edit(p.copy(x=it))},valueRange=-0.5f..0.5f)
 Text("세로 위치");Slider(p.y,{edit(p.copy(y=it))},valueRange=-0.5f..0.5f)
 Text("회전");Slider(p.angle,{edit(p.copy(angle=it))},valueRange=-180f..180f)
 Row{TextButton(enabled=undo.isNotEmpty(),onClick={redo.add(panels);panels=undo.removeAt(undo.lastIndex)}){Text("실행 취소")};TextButton(enabled=redo.isNotEmpty(),onClick={undo.add(panels);panels=redo.removeAt(redo.lastIndex)}){Text("다시 실행")}}
 Button(onClick={
 try{val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"Wallpaper_"+System.currentTimeMillis()+".png");put(MediaStore.Images.Media.MIME_TYPE,"image/png");put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/WallpaperStudio");put(MediaStore.Images.Media.IS_PENDING,1)}
 val uri=contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:error("저장 실패")
 try{contentResolver.openOutputStream(uri)?.use{check(render(panels,1440,3120).compress(Bitmap.CompressFormat.PNG,100,it))}?:error("저장 실패");contentResolver.update(uri,ContentValues().apply{put(MediaStore.Images.Media.IS_PENDING,0)},null,null)}catch(e:Exception){contentResolver.delete(uri,null,null);throw e}
 Toast.makeText(this,"배경화면 저장 완료",Toast.LENGTH_SHORT).show()}catch(e:Exception){Toast.makeText(this,"저장 실패",Toast.LENGTH_SHORT).show()}
 },modifier=Modifier.fillMaxWidth()){Text("배경화면 만들기")}
 }
 }
}
