package com.wallpaperstudio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal fun StudioProject.emptyFrames(selected:String?) = layers.filter {
    it.kind=="photo" && it.photo.isEmpty() && !it.hidden && !it.locked
}.sortedByDescending { it.id==selected }

internal fun StudioProject.fillFrames(selected:String?, keys:List<String>): StudioProject {
    val map=emptyFrames(selected).map{it.id}.zip(keys).toMap()
    return copy(layers=layers.map{l->map[l.id]?.let{l.copy(photo=it)}?:l})
}

internal fun StudioProject.reorder(id:String, delta:Int): StudioProject {
    val i=layers.indexOfFirst{it.id==id}
    if(i<0 || layers[i].locked)return this
    val list=layers.toMutableList()
    val j=(i+delta).coerceIn(0,list.lastIndex)
    list.add(j,list.removeAt(i))
    return copy(layers=list)
}

@Composable internal fun Details(title:String,block:@Composable ()->Unit){
 var open by remember(title){mutableStateOf(false)}
 TextButton(onClick={open=!open},modifier=Modifier.fillMaxWidth()){
   Text(title); Spacer(Modifier.weight(1f));Text(if(open)"접기  −" else "펼치기  +")
 }
 if(open)block()
}

@Composable internal fun LayerLine(l:StudioLayer,storage:StudioStorage,selected:Boolean,
 select:()->Unit,move:(Int)->Unit,lock:()->Unit,hide:()->Unit){
 val label=when(l.kind){"photo"->if(l.photo.isEmpty())"빈 프레임" else "사진";"text","bubble"->l.text;"shape"->"장식";else->"효과"}
 val thumb=remember(l){renderStudio(StudioProject(listOf(l.copy(hidden=false))),82,178,storage::bitmap).asImageBitmap()}
 val moveNow by rememberUpdatedState(move)
 var shift by remember{mutableFloatStateOf(0f)}
 Row(Modifier.fillMaxWidth().height(64.dp).background(if(selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,RoundedCornerShape(16.dp)),verticalAlignment=Alignment.CenterVertically){
   Box(Modifier.width(44.dp).fillMaxHeight().pointerInput(l.locked){
     if(!l.locked) detectVerticalDragGestures(onDragStart={shift=0f},onDragCancel={shift=0f},onDragEnd={
       moveNow((-shift/69.dp.toPx()).roundToInt());shift=0f
     }){event,d->event.consume();shift+=d}
   },contentAlignment=Alignment.Center){
     Text(if(shift==0f)"☰" else (if(shift<0)"↑" else "↓")+kotlin.math.abs(shift/sizeUnit()).roundToInt(),color=MaterialTheme.colorScheme.primary)
   }
   Row(Modifier.weight(1f).clickable(onClick=select),verticalAlignment=Alignment.CenterVertically){
     Image(thumb,label,Modifier.height(54.dp).width(28.dp))
     Text(label,Modifier.padding(start=8.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
   }
   TextButton(onClick=lock){Text(if(l.locked)"해제" else "잠금")}
   TextButton(onClick=hide){Text(if(l.hidden)"표시" else "숨김")}
 }
}
@Composable private fun sizeUnit()=with(androidx.compose.ui.platform.LocalDensity.current){69.dp.toPx()}

@Composable internal fun SavedCard(n:String,template:Boolean,version:Int,storage:StudioStorage,load:()->Unit,remove:()->Unit){
 var confirm by remember{mutableStateOf(false)}
 val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,n,template,version){
   value=withContext(Dispatchers.IO){try{renderStudio(storage.load(n,template),126,273,storage::bitmap).asImageBitmap()}catch(_:Exception){null}}
 }
 Column(Modifier.width(118.dp).padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally){
   Surface(onClick=load,shape=RoundedCornerShape(15.dp),color=MaterialTheme.colorScheme.background){
     Column(Modifier.width(108.dp).padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){
       Box(Modifier.height(116.dp)){image?.let{Image(it,n,Modifier.fillMaxHeight())}}
       Text(n,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=14.sp)
     }
   }
   TextButton(onClick={confirm=true}){Text("삭제",color=MaterialTheme.colorScheme.error)}
 }
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("‘$n’ 삭제")},text={Text("저장된 항목을 삭제하면 되돌릴 수 없습니다.")},
   confirmButton={TextButton(onClick={confirm=false;remove()}){Text("삭제")}},
   dismissButton={TextButton(onClick={confirm=false}){Text("취소")}})
}
