package com.wallpaperstudio

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as Tone
import android.content.Context
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import android.view.DragEvent
import android.graphics.Region
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import kotlin.math.*
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable private fun Actions(content:@Composable RowScope.()->Unit){
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically,content=content)
}
private data class SliderTransaction(val begin:()->Unit,val end:()->Unit)
private val LocalSliderTransaction=staticCompositionLocalOf{SliderTransaction({}, {})}
@Composable private fun Num(label:String,value:Float,range:ClosedFloatingPointRange<Float>,enabled:Boolean=true,onValue:(Float)->Unit){
 val transaction=LocalSliderTransaction.current
 var active by remember{mutableStateOf(false)}
 val latest by rememberUpdatedState(transaction)
 DisposableEffect(Unit){onDispose{if(active)latest.end()}}
 val step=if(range.endInclusive-range.start<=10f).01f else 1f
 val reset=when(label){
 "꼭짓점 X","꼭짓점 Y"->remember{value}
 "확대·축소","대비","채도","배경 확대","투명도"->1f
 "가로 크기"->.65f;"세로 크기","꼬리 위치"->.3f;"꼬리 기울기"->.05f
 "글자 크기"->65f;"테두리"->4f;"인접 컷 간격(px)"->20f
 "글자 가로 위치","글자 세로 위치"->.5f
 "가로 위치","세로 위치"->if(range.start==-.5f).5f else 0f
 else->0f
 }
 var edit by remember{mutableStateOf(false)}
 val number=String.format(java.util.Locale.US,"%.2f",value)
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
 Text(label,Modifier.weight(1f),fontWeight=FontWeight.Medium)
 StudioIconAction("minus","$label 감소",enabled){onValue((value-step).coerceIn(range))}
 TextButton(onClick={edit=true},enabled=enabled,contentPadding=PaddingValues(2.dp)){Text(number)}
 StudioIconAction("plus","$label 증가",enabled){onValue((value+step).coerceIn(range))}
 TextButton(onClick={onValue(reset.coerceIn(range))},enabled=enabled){Text("초기화")}
 }
 if(edit){
 var raw by remember{mutableStateOf(number)}
 val parsed=raw.replace(',','.').toFloatOrNull()?.takeIf{it.isFinite() && it in range}
 AlertDialog(onDismissRequest={edit=false},title={Text(label)},text={Column{
 OutlinedTextField(raw,{raw=it},singleLine=true,isError=parsed==null,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
 Text("${range.start} ~ ${range.endInclusive}")
 if(range.start<0)TextButton(onClick={raw=if(raw.startsWith("-"))raw.drop(1) else "-"+raw}){Text("부호 변경")}
 }},confirmButton={TextButton(enabled=parsed!=null,onClick={parsed?.let(onValue);edit=false}){Text("적용")}},dismissButton={TextButton(onClick={edit=false}){Text("취소")}})
 }
 Slider(value.coerceIn(range.start,range.endInclusive),{v->if(!active){active=true;transaction.begin()};onValue(v)},onValueChangeFinished={if(active){active=false;transaction.end()}},valueRange=range,enabled=enabled)
}
@Composable private fun Choices(names:List<String>,current:Int,onSelect:(Int)->Unit){
 Actions{names.forEachIndexed{i,n->FilterChip(selected=current==i,onClick={onSelect(i)},label={Text(n)},modifier=Modifier.padding(end=4.dp))}}
}
@Composable private fun ColorField(label:String,value:Int,onValue:(Int)->Unit){
 var str by remember(value){mutableStateOf(String.format("%06X",value and 0xffffff))}
 Text(label,fontWeight=FontWeight.SemiBold)
 Actions{listOf("#17181C","#FFFFFF","#FFE1EA","#B6D9FF","#D2F5DE","#FFDB96","#FF525C","#5960DF","#805839","#90949C").map{Color.parseColor(it)}.forEach{v->
 Box(Modifier.size(44.dp).clickable{onValue(v)}.padding(4.dp).border(if(v==value)3.dp else 1.dp,if(v==value)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,RoundedCornerShape(50)).padding(3.dp).background(Tone(v),RoundedCornerShape(50)))
 }}
 Details("HEX 색상 코드"){OutlinedTextField(str,{s->str=s.take(6);if(str.length==6)str.toIntOrNull(16)?.let{onValue(it or 0xff000000.toInt())}},label={Text(label+" HEX")},singleLine=true,modifier=Modifier.fillMaxWidth())}
}
private fun pointInside(l:StudioLayer,x:Float,y:Float):Boolean{
 val dx=(x-l.cx)*1440f;val dy=(y-l.cy)*3120f;val a=-l.rotation*PI/180
 val xx=(dx*cos(a)-dy*sin(a)).toFloat();val yy=(dx*sin(a)+dy*cos(a)).toFloat()
 if(l.kind!="photo"&&l.kind!="shape")return abs(xx)<=l.w*720 && abs(yy)<=l.h*1560
 val p=studioPath(l,l.w*1440f,l.h*3120f);val region=Region();region.setPath(p,Region(-10000,-10000,10000,10000));return region.contains(xx.toInt(),yy.toInt())
}
@Composable fun StudioEditor(onUpdate:()->Unit){
 val context=LocalContext.current
 val storage=remember{StudioStorage(context)}
 var project by androidx.compose.runtime.saveable.rememberSaveable(stateSaver=androidx.compose.runtime.saveable.Saver<StudioProject,String>(save={it.toJson().toString()},restore={projectFromJson(org.json.JSONObject(it))})){mutableStateOf(StudioProject(studioTemplate(6)))}
 var selected by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(project.layers.firstOrNull()?.id)}
 var level by remember{mutableIntStateOf(1)}
 var section by androidx.compose.runtime.saveable.rememberSaveable{mutableIntStateOf(0)}
 var dragMode by androidx.compose.runtime.saveable.rememberSaveable{mutableIntStateOf(0)}
 var vertex by remember{mutableIntStateOf(0)}
 var edgeGap by remember{mutableFloatStateOf(20f)}
 var templateIndex by remember{mutableIntStateOf(6)}
 var mergeId by remember{mutableStateOf<String?>(null)}
 var pickTarget by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf<String?>(null)}
 var name by remember{mutableStateOf("내 배경화면")}
 var filesVersion by remember{mutableIntStateOf(0)}
 var confirmLayout by remember{mutableIntStateOf(-1)}
 var showHome by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(true)}
 var previewZoom by remember{mutableFloatStateOf(1f)}
 var fullPreview by remember{mutableStateOf(false)}
 var guides by remember{mutableStateOf(false)}
 var showHelp by remember{mutableStateOf(false)}
 var templateFilter by remember{mutableIntStateOf(0)}
 val panelScroll=rememberScrollState()
 LaunchedEffect(section){panelScroll.scrollTo(0)}
 var fitting by remember{mutableStateOf(false)}
 var exporting by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 val undo=remember{mutableStateListOf<StudioProject>()};val redo=remember{mutableStateListOf<StudioProject>()}
 var sliderActive by remember{mutableStateOf(false)}
 fun toast(s:String){Toast.makeText(context,s,Toast.LENGTH_SHORT).show()}
 fun snapshot(){undo.add(project);if(undo.size>60)undo.removeAt(0);redo.clear()}
 fun change(next:StudioProject){if(project!=next){if(!sliderActive)snapshot();project=next}}
 fun updateLayer(id:String,transform:(StudioLayer)->StudioLayer,force:Boolean=false,record:Boolean=true){
 val next=project.copy(layers=project.layers.map{if(it.id==id&&(!it.locked||force))transform(it)else it})
 if(record)change(next)else project=next
 }
 fun add(l:StudioLayer){change(project.copy(layers=project.layers+l));selected=l.id}
 fun choose(id:String?){selected=id;vertex=0}
 fun restore(p:StudioProject){change(p);choose(p.layers.firstOrNull()?.id)}
 fun moveOrder(id:String,delta:Int){change(project.reorder(id,delta))}
 fun insert(uris:List<Uri>){
 if(uris.isEmpty())return
 val slots=project.emptyFrames(selected)
 if(slots.isEmpty()){toast("빈 프레임이 없습니다. 사진 교체 또는 프레임 추가를 선택하세요");return}
 val keys=uris.take(slots.size).map{storage.importPhoto(it)}
 change(project.fillFrames(selected,keys));choose(slots.first().id)
 section=1;dragMode=3
 if(uris.size>keys.size)toast("빈 프레임 ${keys.size}개에만 넣었습니다")
 }
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
 val id=pickTarget;pickTarget=null
 if(uri!=null)try{
 when(id){
 "background"->change(project.copy(backgroundPhoto=storage.importPhoto(uri)))
 null->insert(listOf(uri))
 else->{val key=storage.importPhoto(uri);updateLayer(id,{it.copy(photo=key)});choose(id);dragMode=3;section=1}
 }
 }catch(e:Exception){toast("사진 불러오기 실패")}
 }
 val multi=rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()){uris->
 try{insert(uris)}catch(e:Exception){toast("사진 가져오기 실패")}
 }
 val view=LocalView.current
 val onDrop by rememberUpdatedState<(DragEvent)->Boolean>({ event->
 val activity=context as? Activity
 val permission=activity?.requestDragAndDropPermissions(event)
 try{
 val items=event.clipData
 val dropped=(0 until (items?.itemCount?:0)).mapNotNull{i->items?.getItemAt(i)?.uri}.filter{it.scheme=="content"}
 insert(dropped);dropped.isNotEmpty()
 }catch(e:Exception){toast("드롭한 사진을 열 수 없습니다");false}finally{permission?.release()}
 })
 DisposableEffect(view){
 view.setOnDragListener{_,event->when(event.action){DragEvent.ACTION_DRAG_STARTED->event.clipDescription?.hasMimeType("image/*")==true;DragEvent.ACTION_DROP->onDrop(event);else->true}}
 onDispose{view.setOnDragListener(null)}
 }
 val layer=project.layers.firstOrNull{it.id==selected}
 val preview=remember(project,selected,fullPreview){renderStudio(project,540,1170,storage::bitmap,if(fullPreview)null else selected).asImageBitmap()}
 val currentProject by rememberUpdatedState(project)
 val currentSelected by rememberUpdatedState(selected)
 val currentMode by rememberUpdatedState(dragMode)
 if(showHome){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Row(verticalAlignment=Alignment.CenterVertically){
 Image(painterResource(R.drawable.studio_icon),null,Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)))
 Spacer(Modifier.width(12.dp))
 Column{Text("Wallpaper Studio",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text("나만의 배경화면을 만들어 보세요",style=MaterialTheme.typography.bodySmall)}
 }
 Spacer(Modifier.height(8.dp))
 Text("제작 시작",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
 StudioModeCard("일반 배경화면","한 장의 사진과 글자로 심플하게","photo"){restore(StudioProject(listOf(StudioLayer(w=.95f,h=.85f))));section=1;templateIndex=-1;showHome=false;previewZoom=1f;fullPreview=false}
 StudioModeCard("만화형 배경화면","15가지 만화 컷 템플릿","grid"){restore(StudioProject(studioTemplate(6)));section=0;templateIndex=6;showHome=false;previewZoom=1f;fullPreview=false}
 StudioModeCard("콜라주 배경화면","다양한 프레임을 자유롭게 조합","frame"){restore(StudioProject(studioTemplate(5)));section=2;templateIndex=5;showHome=false;previewZoom=1f;fullPreview=false}
 StudioModeCard("자유 제작","빈 화면에서 직접 구성","layers"){restore(StudioProject());section=2;templateIndex=-1;showHome=false;previewZoom=1f;fullPreview=false}
 OutlinedButton(onClick={showHome=false},modifier=Modifier.fillMaxWidth()){Text("편집 계속하기")}
 OutlinedButton(onClick={section=7;showHome=false;fullPreview=false},modifier=Modifier.fillMaxWidth()){Text("작업 불러오기")}
 TextButton(onClick=onUpdate){Text("업데이트 확인")}
 }
 }else CompositionLocalProvider(LocalSliderTransaction provides SliderTransaction({if(!sliderActive){snapshot();sliderActive=true}}, {sliderActive=false})){
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().imePadding()){
 StudioHeader(undo.isNotEmpty(),redo.isNotEmpty(),
 onBack={showHome=true},onUndo={redo.add(project);project=undo.removeAt(undo.lastIndex);if(project.layers.none{it.id==selected})choose(project.layers.lastOrNull()?.id)},
 onRedo={undo.add(project);project=redo.removeAt(redo.lastIndex);if(project.layers.none{it.id==selected})choose(project.layers.lastOrNull()?.id)},
 onHelp={showHelp=true},onUpdate=onUpdate,onSave={section=7;fullPreview=false})
 val panelWeight by animateFloatAsState(listOf(.30f,.78f,1.85f)[level],label="panel")
 Row(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),verticalAlignment=Alignment.CenterVertically){
 BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().padding(horizontal=5.dp).clipToBounds(),contentAlignment=Alignment.Center){
 val fittedWidth=minOf(maxWidth,maxHeight*(1440f/3120f))
 val drawWidth=fittedWidth*previewZoom
 val drawHeight=drawWidth*(3120f/1440f)
 if(drawWidth>0.dp&&drawHeight>0.dp){
 Box(Modifier.requiredSize(drawWidth,drawHeight).border(1.dp,MaterialTheme.colorScheme.outline)){
 Image(preview,"배경화면 미리보기",Modifier.matchParentSize()
 .pointerInput(fullPreview){if(fullPreview)return@pointerInput;detectTapGestures{pos->val x=pos.x/size.width;val y=pos.y/size.height;val hit=currentProject.layers.lastOrNull{!it.hidden&&pointInside(it,x,y)}
 choose(hit?.id)
 if(hit!=null){
 section=when{hit.locked->6;hit.kind=="photo" && mergeId==null->1;hit.kind=="text"->3;hit.kind=="effect"||hit.kind=="bubble"->4;else->2}
 dragMode=if(section==1)3 else 0
 if(level==0)level=1
 if(section==1 && hit.photo.isEmpty()){pickTarget=hit.id;picker.launch("image/*")}
 }}}
 .pointerInput(dragMode,fullPreview){
 if(dragMode==3||fullPreview)return@pointerInput
 var active:String?=null
 detectDragGestures(onDragStart={
 val l=currentProject.layers.firstOrNull{it.id==currentSelected&&!it.locked&&!it.hidden}
 active=l?.id;if(l!=null){if(currentMode==2&&l.shape==16)vertex=nearestVertex(l,it.x/size.width*1440f,it.y/size.height*3120f);snapshot()}
 },onDragEnd={active=null},onDragCancel={active=null}){changeEvent,amount->
 val id=active
 if(id!=null){changeEvent.consume();val dx=amount.x/size.width;val dy=amount.y/size.height
 updateLayer(id,{l->val a=-l.rotation*PI/180;val xx=(dx*1440*cos(a)-dy*3120*sin(a)).toFloat()/1440;val yy=(dx*1440*sin(a)+dy*3120*cos(a)).toFloat()/3120
 when(currentMode){
 1->l.copy(px=(l.px+xx/l.w).coerceIn(-2f,2f),py=(l.py+yy/l.h).coerceIn(-2f,2f))
 2->if(l.shape==16&&vertex in l.vertices.indices)l.copy(vertices=l.vertices.mapIndexed{i,p->if(i==vertex)(p.first+xx/l.w).coerceIn(-1f,2f) to (p.second+yy/l.h).coerceIn(-1f,2f) else p})else l
 else->l.copy(cx=(l.cx+dx).coerceIn(-.5f,1.5f),cy=(l.cy+dy).coerceIn(-.5f,1.5f))
 }},record=false)
 }
 }
 }
 .pointerInput(dragMode,fullPreview){
 if(dragMode!=3||fullPreview)return@pointerInput
 awaitEachGesture {
 val down=awaitFirstDown(requireUnconsumed=false)
 val id=currentSelected
 val initial=currentProject.layers.firstOrNull{it.id==id&&it.kind=="photo"&&!it.locked&&!it.hidden&&it.photo.isNotEmpty()}
 var recorded=false
 do{
 val event=awaitPointerEvent()
 if(event.changes.any{it.isConsumed})break
 if(initial!=null && event.changes.any{it.pressed&&it.previousPressed} && (recorded || event.changes.size>=2 || (event.changes.first().position-down.position).getDistance()>viewConfiguration.touchSlop)){
 val zoom=event.calculateZoom();val rotation=event.calculateRotation();val pan=event.calculatePan()
 val pivot=event.calculateCentroid(useCurrent=false)
 if(pivot.x.isFinite()&&pivot.y.isFinite()&&zoom.isFinite()&&rotation.isFinite()&&(abs(zoom-1f)>.0001f||abs(rotation)>.001f||pan.getDistance()>.01f)){
 if(!recorded){snapshot();recorded=true}
 updateLayer(initial.id,{l->
 val w=l.w*1440f;val h=l.h*3120f
 val oldPivot=worldToLocal(l,pivot.x/size.width*1440f to pivot.y/size.height*3120f)
 val newPivot=worldToLocal(l,(pivot.x+pan.x)/size.width*1440f to (pivot.y+pan.y)/size.height*3120f)
 val oldX=(oldPivot.first-.5f)*w;val oldY=(oldPivot.second-.5f)*h
 val newX=(newPivot.first-.5f)*w;val newY=(newPivot.second-.5f)*h
 val rect=studioPhotoRect(l)
 val dx=rect.centerX()+l.px*w-oldX;val dy=rect.centerY()+l.py*h-oldY
 val nextZoom=(l.zoom*zoom).coerceIn(.1f,5f);val k=nextZoom/l.zoom
 val a=rotation*PI/180
 val x=newX+k*(dx*cos(a)-dy*sin(a)).toFloat()
 val y=newY+k*(dx*sin(a)+dy*cos(a)).toFloat()
 l.copy(zoom=nextZoom,photoRotation=((l.photoRotation+rotation+180f)%360f+360f)%360f-180f,px=((x-rect.centerX())/w).coerceIn(-2f,2f),py=((y-rect.centerY())/h).coerceIn(-2f,2f))
 },record=false)
 event.changes.forEach{if(it.positionChanged())it.consume()}
 }
 }
 }while(event.changes.any{it.pressed})
 }
 },contentScale=ContentScale.FillBounds)
 if(guides&&!fullPreview)StudioGuides(Modifier.matchParentSize())
 }
 }
 }
 }
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
 StudioIconAction("guide","가이드"){guides=!guides}
 StudioIconAction("minus","축소",previewZoom>.5f){previewZoom-=.25f}
 TextButton(onClick={previewZoom=1f}){Text("${(previewZoom*100).toInt()}%")}
 StudioIconAction("plus","확대",previewZoom<2f){previewZoom+=.25f}
 StudioIconAction("rotate","90도 회전",!fullPreview && layer?.locked==false){layer?.let{l->updateLayer(l.id,{it.copy(rotation=((it.rotation+630f)%360f)-180f)})}}
 TextButton(onClick={fullPreview=!fullPreview;previewZoom=1f}){Text(if(fullPreview)"편집" else "전체 보기")}
 }
 if(!fullPreview){
 Row(Modifier.fillMaxWidth().height(30.dp).pointerInput(Unit){
 var distance=0f
 detectVerticalDragGestures(onDragStart={distance=0f},onDragEnd={if(abs(distance)>12.dp.toPx())level=(level+if(distance<0)1 else -1).coerceIn(0,2)}){c,d->c.consume();distance+=d}
 }.clickable{level=(level+1)%3},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
 Box(Modifier.width(48.dp).height(5.dp).background(MaterialTheme.colorScheme.outline,RoundedCornerShape(50)))
 Spacer(Modifier.width(10.dp));Text(listOf("작게","보통","크게")[level],fontSize=12.sp)
 }
 StudioTabs(section){section=it;dragMode=if(it==1)3 else 0;if(it!=2)mergeId=null;if(level==0)level=1}
 Surface(Modifier.weight(panelWeight).fillMaxWidth(),shape=RoundedCornerShape(topStart=24.dp,topEnd=24.dp),color=MaterialTheme.colorScheme.surface.copy(alpha=.94f)){
 AnimatedContent(targetState=section,transitionSpec={
 (scaleIn(tween(300),initialScale=.52f)+fadeIn(tween(280))) togetherWith
 (scaleOut(tween(260),targetScale=.5f)+fadeOut(tween(170)))
 },label="도구 확대 전환"){page->
 Column(Modifier.fillMaxSize().verticalScroll(if(page==section)panelScroll else rememberScrollState()).padding(horizontal=14.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
 if(page==1 && layer?.kind=="photo" && layer.photo.isNotEmpty()){
 val target=layer
 Button(enabled=!target.locked && !target.hidden && !fitting,onClick={
 fitting=true
 scope.launch{
 try{
 val result=withContext(Dispatchers.Default){autoFit(target,requireNotNull(storage.bitmap(target.photo)))}
 if(selected==target.id && project.layers.any{it==target} && !sliderActive){
 updateLayer(target.id,{result});dragMode=3
 }else toast("선택 또는 사진이 변경되어 적용하지 않았습니다")
 }catch(e:kotlinx.coroutines.CancellationException){throw e}
 catch(e:Exception){toast("사진을 분석하지 못했습니다")}
 finally{fitting=false}
 }
 },modifier=Modifier.fillMaxWidth()){
 StudioGlyph("fit");Spacer(Modifier.width(8.dp));Text(if(fitting)"사진 분석 중…" else "자동 맞춤")
 }
 }else if(page!=2)StudioPanelTitle(page)
 if(page==1 && layer?.photo?.isNotEmpty()==true)Choices(listOf("사진 이동·확대·회전","프레임 이동"),if(dragMode==3)0 else 1){dragMode=if(it==0)3 else 0}
 if(page==2 && layer?.shape==16)Choices(listOf("프레임 이동","꼭짓점 이동"),if(dragMode==2)1 else 0){dragMode=it*2}
 when(page){
 0->{
 Choices(listOf("전체","기본 배치","사선 컷","강조형"),templateFilter){templateFilter=it}
 Actions{templateNames.forEachIndexed{i,n->
 if(templateFilter==0 || templateFilter==when(i){0,1,3,5->1;2,9,11,14->3;else->2}){
 val thumb=remember(i){renderStudio(StudioProject(studioTemplate(i)),108,234,{null}).asImageBitmap()}
 Surface(onClick={confirmLayout=i},shape=RoundedCornerShape(12.dp),border=androidx.compose.foundation.BorderStroke(if(templateIndex==i)2.dp else 1.dp,if(templateIndex==i)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.width(104.dp).padding(4.dp)){
 Column(Modifier.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
 Image(thumb,n,Modifier.height(112.dp).aspectRatio(1440f/3120f))
 Text(n,fontSize=11.sp,maxLines=2,fontWeight=if(templateIndex==i)FontWeight.Bold else FontWeight.Normal,color=if(templateIndex==i)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
 }
 }
 }
 }}
 Actions{TextButton(onClick={restore(StudioProject(listOf(StudioLayer(w=.95f,h=.85f))))}){Text("일반 배경화면")};TextButton(onClick={add(StudioLayer())}){Text("콜라주 프레임 추가")};TextButton(onClick={restore(StudioProject())}){Text("빈 화면")}}
 }
 1->{
 val count=project.emptyFrames(selected).size
 Actions{
 if(count>0){
 Button(onClick={pickTarget=null;picker.launch("image/*")}){Text("사진 넣기")}
 TextButton(onClick={multi.launch("image/*")}){Text("여러 장 넣기 · 빈칸 $count")}
 }else Text("빈 프레임 없음")
 TextButton(onClick={add(StudioLayer());section=2;dragMode=0}){Text("프레임 추가")}
 }
 if(layer?.kind=="photo"){
 val l=layer
 Actions{TextButton(enabled=!l.locked,onClick={pickTarget=l.id;picker.launch("image/*")}){Text("사진 교체")};TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{it.copy(photo="")})}){Text("사진 삭제")}}
 Num("확대·축소",l.zoom,.1f..5f,!l.locked){v->updateLayer(l.id,{it.copy(zoom=v)})}
 Num("가로 위치",l.px,-2f..2f,!l.locked){v->updateLayer(l.id,{it.copy(px=v)})}
 Num("세로 위치",l.py,-2f..2f,!l.locked){v->updateLayer(l.id,{it.copy(py=v)})}
 Num("사진 회전",l.photoRotation,-180f..180f,!l.locked){v->updateLayer(l.id,{it.copy(photoRotation=v)})}
 FilterChip(selected=l.mirrorPhoto,onClick={updateLayer(l.id,{it.copy(mirrorPhoto=!it.mirrorPhoto)})},enabled=!l.locked,label={Text("좌우 반전")})
 Details("밝기 · 대비 · 채도"){
 Num("밝기",l.brightness,-128f..128f,!l.locked){v->updateLayer(l.id,{it.copy(brightness=v)})}
 Num("대비",l.contrast,0f..3f,!l.locked){v->updateLayer(l.id,{it.copy(contrast=v)})}
 Num("채도",l.saturation,0f..2f,!l.locked){v->updateLayer(l.id,{it.copy(saturation=v)})}
 }
 Actions{TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{it.copy(saturation=0f)})}){Text("흑백 변환")};TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{it.copy(photoBounds=emptyList(),zoom=1f,px=0f,py=0f,photoRotation=0f,mirrorPhoto=false)})}){Text("사진을 프레임에 맞추기")}}
 }
 }
 2->{
 TextButton(onClick={add(StudioLayer())}){Text("프레임 추가")}
 Details("전체 프레임 · 컷 간격"){
 fun group(dx:Float=0f,dy:Float=0f,scale:Float=1f,angle:Float=0f,gap:Float=1f){
 val a=angle*PI/180
 change(project.copy(layers=project.layers.map{l->
 if(l.locked||(l.kind!="photo"&&l.kind!="shape"))l else {
 val x=(l.cx-.5f)*1440f*scale;val y=(l.cy-.5f)*3120f*scale
 l.copy(cx=.5f+(x*cos(a)-y*sin(a)).toFloat()/1440f+dx,cy=.5f+(x*sin(a)+y*cos(a)).toFloat()/3120f+dy,w=(l.w*scale*gap).coerceIn(.02f,2f),h=(l.h*scale*gap).coerceIn(.02f,2f),rotation=(l.rotation+angle)%360)
 }}))
 }
 Actions{TextButton(onClick={group(dx=-.01f)}){Text("←")};TextButton(onClick={group(dx=.01f)}){Text("→")};TextButton(onClick={group(dy=-.01f)}){Text("↑")};TextButton(onClick={group(dy=.01f)}){Text("↓")}}
 Actions{TextButton(onClick={group(scale=1.05f)}){Text("묶음 확대")};TextButton(onClick={group(scale=.95f)}){Text("묶음 축소")};TextButton(onClick={group(angle=5f)}){Text("묶음 회전 +")};TextButton(onClick={group(angle=-5f)}){Text("묶음 회전 −")}}
 Actions{TextButton(onClick={group(gap=.96f)}){Text("컷 간격 늘리기")};TextButton(onClick={group(gap=1.04f)}){Text("컷 간격 줄이기")}}
 
 }
 if(layer!=null){
 val l=layer
 if(l.kind=="photo"||l.kind=="shape"){
 Actions{shapeNames.forEachIndexed{v,n->
 val thumb=remember(v){renderStudio(StudioProject(listOf(StudioLayer(shape=v,w=.68f,h=.34f))),96,208,{null}).asImageBitmap()}
 Column(Modifier.width(92.dp).padding(3.dp),horizontalAlignment=Alignment.CenterHorizontally){
 Image(thumb,n,Modifier.height(78.dp).aspectRatio(1440f/3120f))
 FilterChip(l.shape==v,{updateLayer(l.id,{it.copy(shape=v,vertices=if(v==16)layerPolygon(it)else emptyList(),extraContours=if(v==16&&it.shape==16)it.extraContours else emptyList(),photoBounds=emptyList(),w=if(v==1||v==3)(it.h*3120f/1440f).coerceAtMost(2f) else it.w)})},{Text(n,maxLines=2)})
 }
 }}
 Details("꼭짓점 · 분할 · 병합"){
 if(l.shape==16&&l.vertices.isNotEmpty()){
 if(l.extraContours.isNotEmpty()){
 Text("복합 프레임: 경계를 선택하여 꼭짓점을 편집하세요")
 Choices((0..l.extraContours.size).map{"경계 "+(it+1)},0){index->
 if(index>0){updateLayer(l.id,{val contours=listOf(it.vertices)+it.extraContours;it.copy(vertices=contours[index],extraContours=contours.filterIndexed{i,_->i!=index})});vertex=0}
 }
 }
 val vi=vertex.coerceIn(l.vertices.indices)
 Choices(l.vertices.indices.map{"점 "+(it+1)},vi){vertex=it;dragMode=2}
 Num("꼭짓점 X",l.vertices[vi].first,-1f..2f,!l.locked){v->updateLayer(l.id,{it.copy(vertices=it.vertices.mapIndexed{i,p->if(i==vi)v to p.second else p})})}
 Num("꼭짓점 Y",l.vertices[vi].second,-1f..2f,!l.locked){v->updateLayer(l.id,{it.copy(vertices=it.vertices.mapIndexed{i,p->if(i==vi)p.first to v else p})})}
 Actions{TextButton(onClick={updateLayer(l.id,{val a=it.vertices[vi];val b=it.vertices[(vi+1)%it.vertices.size];it.copy(vertices=it.vertices.toMutableList().apply{add(vi+1,(a.first+b.first)/2 to (a.second+b.second)/2)})})}){Text("점 추가")};TextButton(enabled=l.vertices.size>3,onClick={updateLayer(l.id,{it.copy(vertices=it.vertices.filterIndexed{i,_->i!=vi})});vertex=0}){Text("점 삭제")}}
 }
 if(l.shape==16&&l.vertices.size>=3){
 Text("선택한 점부터 다음 점까지의 경계선")
 Num("인접 컷 간격(px)",edgeGap,0f..120f){edgeGap=it}
 Actions{TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{adjustEdge(it,vertex,0f,3f)})}){Text("각도 +3°")};TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{adjustEdge(it,vertex,0f,-3f)})}){Text("각도 −3°")};TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{adjustEdge(it,vertex,10f,0f)})}){Text("경계 +10")};TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{adjustEdge(it,vertex,-10f,0f)})}){Text("경계 −10")}}
 TextButton(enabled=!l.locked,onClick={updateLayer(l.id,{alignEdge(it,vertex,project.layers,edgeGap)})}){Text("인접 경계 자동 정렬")}
 }
 Actions{listOf(0,1,2).forEach{direction->TextButton(enabled=!l.locked,onClick={val parts=splitStudioPanel(l,direction,edgeGap);if(parts.size==2){change(project.copy(layers=project.layers.flatMap{if(it.id==l.id)parts else listOf(it)}));choose(parts.first().id)}else toast("분할할 수 없는 모양")}){Text(listOf("좌우 분할","상하 분할","사선 분할")[direction])}}}
 TextButton(onClick={mergeId=l.id;toast("병합할 다른 프레임을 선택하세요")}){Text("병합 대상 지정")}
 if(mergeId!=null&&mergeId!=l.id){
 Text("가까운 평행 경계는 설정한 간격 이내에서 연결합니다. 다른 사진은 실행 취소로 복구할 수 있습니다.")
 TextButton(onClick={
 val other=project.layers.firstOrNull{it.id==mergeId}
 if(other!=null&&!other.locked&&!l.locked&&(other.kind=="photo"||other.kind=="shape")){
 val merged=mergePanels(l,other,edgeGap)
 if(merged!=null){change(project.copy(layers=project.layers.filter{it.id!=other.id}.map{if(it.id==l.id)merged else it}));mergeId=null}else toast("병합할 수 없는 모양")
 }}){Text("두 컷 병합 (선택 사진 유지)")}}
 }
 }
 Details("크기 · 위치 · 회전"){
 Num("가로 크기",l.w,.02f..2f,!l.locked){v->updateLayer(l.id,{if(it.kind in listOf("photo","shape")&&it.shape in listOf(1,3))it.copy(w=v,h=v*1440f/3120f)else it.copy(w=v)})}
 Num("세로 크기",l.h,.02f..2f,!l.locked){v->updateLayer(l.id,{if(it.kind in listOf("photo","shape")&&it.shape in listOf(1,3)){val w=(v*3120f/1440f).coerceAtMost(2f);it.copy(w=w,h=w*1440f/3120f)}else it.copy(h=v)})}
 Num("가로 위치",l.cx,-.5f..1.5f,!l.locked){v->updateLayer(l.id,{it.copy(cx=v)})}
 Num("세로 위치",l.cy,-.5f..1.5f,!l.locked){v->updateLayer(l.id,{it.copy(cy=v)})}
 Num("회전",l.rotation,-180f..180f,!l.locked){v->updateLayer(l.id,{it.copy(rotation=v)})}
 }
 Details("테두리 · 채우기"){
 Num("테두리",l.border,0f..50f,!l.locked){v->updateLayer(l.id,{it.copy(border=v)})}
 ColorField("테두리",l.borderColor){v->updateLayer(l.id,{it.copy(borderColor=v)})}
 ColorField("프레임 내부",l.fill){v->updateLayer(l.id,{it.copy(fill=v)})}
 }
 }
 }
 3->{
 TextButton(onClick={add(StudioLayer(kind="text",w=.75f,h=.12f,border=0f))}){Text("이름·글자 추가")}
 if(layer!=null&&(layer.kind=="text"||layer.kind=="bubble")){
 val l=layer
 OutlinedTextField(l.text,{v->updateLayer(l.id,{it.copy(text=v)})},label={Text("내용")},enabled=!l.locked,modifier=Modifier.fillMaxWidth())
 val fonts=listOf("sans-serif","serif","monospace","sans-serif-condensed","casual","cursive")
 Actions{fonts.forEachIndexed{i,f->
 FilterChip(l.font==f,{updateLayer(l.id,{it.copy(font=f)})},{Text("Aa "+listOf("고딕","명조","고정폭","좁게","캐주얼","필기")[i],fontFamily=FontFamily(android.graphics.Typeface.create(f,0)))},modifier=Modifier.padding(end=5.dp))
 }}
 Num("글자 크기",l.fontSize,10f..240f,!l.locked){v->updateLayer(l.id,{it.copy(fontSize=v)})}
 Details("자간 · 외곽선 · 그림자"){
 Num("자간",l.spacing,-10f..50f,!l.locked){v->updateLayer(l.id,{it.copy(spacing=v)})}
 Num("외곽선",l.outline,0f..15f,!l.locked){v->updateLayer(l.id,{it.copy(outline=v)})}
 Num("그림자",l.shadow,0f..30f,!l.locked){v->updateLayer(l.id,{it.copy(shadow=v)})}
 }
 Actions{FilterChip(l.bold,{updateLayer(l.id,{it.copy(bold=!it.bold)})},{Text("굵게")});FilterChip(l.italic,{updateLayer(l.id,{it.copy(italic=!it.italic)})},{Text("기울임")});FilterChip(l.vertical,{updateLayer(l.id,{it.copy(vertical=!it.vertical)})},{Text("세로쓰기")})}
 ColorField("글자색",l.textColor){v->updateLayer(l.id,{it.copy(textColor=v)})}
 ColorField("외곽선색",l.borderColor){v->updateLayer(l.id,{it.copy(borderColor=v)})}
 Details("글자 배치"){
 Num("글자 가로 위치",l.cx,-.5f..1.5f,!l.locked){v->updateLayer(l.id,{it.copy(cx=v)})}
 Num("글자 세로 위치",l.cy,-.5f..1.5f,!l.locked){v->updateLayer(l.id,{it.copy(cy=v)})}
 Num("글자 회전",l.rotation,-180f..180f,!l.locked){v->updateLayer(l.id,{it.copy(rotation=v)})}
 }
 }
 }
 4->{
 Actions{TextButton(onClick={add(StudioLayer(kind="bubble",w=.55f,h=.16f,text="대사"))}){StudioGlyph("bubble");Text(" 말풍선")};TextButton(onClick={add(StudioLayer(kind="effect",w=.95f,h=.8f,border=5f))}){StudioGlyph("burst");Text(" 만화 효과")};TextButton(onClick={add(StudioLayer(kind="text",text="!!",fontSize=130f,bold=true,w=.3f,h=.15f))}){StudioGlyph("text");Text(" 효과음")};TextButton(onClick={add(StudioLayer(kind="shape",shape=6,w=.2f,h=.1f))}){StudioGlyph("frame");Text(" 장식")}}
 if(layer?.kind=="bubble"){val l=layer;Choices(listOf("일반","생각","외침","사각"),l.shape){v->updateLayer(l.id,{it.copy(shape=v)})};Choices(listOf("아래","위","왼쪽","오른쪽"),l.tailSide){v->updateLayer(l.id,{it.copy(tailSide=v)})};Num("꼬리 위치",l.tail,0f..1f,!l.locked){v->updateLayer(l.id,{it.copy(tail=v)})};Num("꼬리 기울기",l.tailLean,-.4f..0.4f,!l.locked){v->updateLayer(l.id,{it.copy(tailLean=v)})};ColorField("말풍선 색",l.fill){v->updateLayer(l.id,{it.copy(fill=v)})};TextButton(onClick={section=3}){Text("대사 편집")}}
 if(layer?.kind=="effect"){val l=layer;Choices(listOf("집중선","속도선","스크린톤"),l.shape){v->updateLayer(l.id,{it.copy(shape=v)})};ColorField("효과 색상",l.textColor){v->updateLayer(l.id,{it.copy(textColor=v)})}}
 }
 5->{
 Actions{listOf("#FFD8E8" to "#B4CFFF","#FFF1C9" to "#FF927A","#B7F4E2" to "#6993E7","#263052" to "#0A0917").forEach{pair->
 val a=Color.parseColor(pair.first);val b=Color.parseColor(pair.second)
 Box(Modifier.padding(4.dp).size(68.dp,48.dp).clip(RoundedCornerShape(12.dp)).background(Brush.verticalGradient(listOf(Tone(a),Tone(b)))).clickable{change(project.copy(bg=a,bg2=b,gradient=true))})
 }}
 ColorField("배경색",project.bg){change(project.copy(bg=it))}
 FilterChip(project.gradient,{change(project.copy(gradient=!project.gradient))},{Text("그라데이션")})
 if(project.gradient)ColorField("두 번째 색",project.bg2){change(project.copy(bg2=it))}
 Actions{TextButton(onClick={pickTarget="background";picker.launch("image/*")}){Text("배경 사진")};TextButton(onClick={change(project.copy(backgroundPhoto=""))}){Text("배경 사진 삭제")}}
 if(project.backgroundPhoto.isNotEmpty()){
 Num("배경 확대",project.bgZoom,.1f..5f){change(project.copy(bgZoom=it))}
 Num("배경 가로 위치",project.bgX,-1f..1f){change(project.copy(bgX=it))}
 Num("배경 세로 위치",project.bgY,-1f..1f){change(project.copy(bgY=it))}
 Num("배경 회전",project.bgRotation,-180f..180f){change(project.copy(bgRotation=it))}
 }
 }
 6->{
 Text("☰를 위아래로 끌어 순서를 바꾸세요",style=MaterialTheme.typography.bodySmall)
 project.layers.asReversed().forEach{l->key(l.id){
 LayerLine(l,storage,l.id==selected,{choose(l.id)},{moveOrder(l.id,it)},{updateLayer(l.id,{it.copy(locked=!it.locked)},true)},{updateLayer(l.id,{it.copy(hidden=!it.hidden)},true)})
 }}
 if(layer!=null){val l=layer;Actions{TextButton(onClick={moveOrder(l.id,1)}){Text("앞으로")};TextButton(onClick={moveOrder(l.id,-1)}){Text("뒤로")};TextButton(onClick={add(l.copy(id=UUID.randomUUID().toString(),locked=false,cx=l.cx+.02f,cy=l.cy+.02f))}){Text("복제")};TextButton(enabled=!l.locked,onClick={change(project.copy(layers=project.layers.filter{it.id!=l.id}));choose(project.layers.lastOrNull()?.id)}){Text("삭제")}}
 Num("투명도",l.opacity,0f..1f,!l.locked){v->updateLayer(l.id,{it.copy(opacity=v)})}
 }
 }
 7->{
 OutlinedTextField(name,{name=it},label={Text("작업 또는 템플릿 이름")},singleLine=true)
 Actions{TextButton(onClick={try{storage.save(name,project);filesVersion++;toast("작업 저장")}catch(e:Exception){toast("저장 실패")}}){Text("작업 저장")};TextButton(onClick={try{storage.save(name,project,true);filesVersion++;toast("템플릿 저장")}catch(e:Exception){toast("저장 실패")}}){Text("템플릿 저장")}}
 val names=remember(filesVersion){storage.names()};val templates=remember(filesVersion){storage.names(true)}
 listOf(false,true).forEach{template->
 val entries=if(template)templates else names
 Text((if(template)"사용자 템플릿" else "저장된 작업")+" · "+entries.size)
 androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth()){
 items(entries.size,key={entries[it]}){index->
 val n=entries[index]
 SavedCard(n,template,filesVersion,storage,{
 try{restore(storage.load(n,template));name=n;section=if(template)1 else 6;dragMode=if(template)3 else 0}catch(e:Exception){toast("불러오기 실패")}
 },{if(storage.remove(n,template))filesVersion++ else toast("삭제 실패")})
 }
 }
 }
 }
 }
 }
 }
 }
 }
 Surface(shadowElevation=3.dp){
 Button(enabled=!exporting,onClick={
 val frozen=project;exporting=true
 scope.launch{
 try{withContext(Dispatchers.IO){saveWallpaper(context,frozen,storage)};toast("배경화면 저장 완료")}
 catch(e:Exception){toast("저장 실패: "+(e.localizedMessage?:"파일을 확인하세요"))}
 finally{exporting=false}
 }
 },modifier=Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp).height(52.dp),shape=RoundedCornerShape(26.dp)){
 StudioGlyph("save",Modifier.size(21.dp));Spacer(Modifier.width(9.dp));Text(if(exporting)"배경화면 저장 중" else "배경화면 만들기",fontWeight=FontWeight.Bold)
 }
 }
 }
 }
 if(showHelp)AlertDialog(onDismissRequest={showHelp=false},title={Text("편집 도움말")},text={Text("갤럭시 S24+ 배경화면 비율은 6:13 (1440 × 3120px)입니다.\n\n가이드와 미리보기 확대는 출력 사진에 포함되지 않습니다.\n\n사진 탭의 자동 맞춤은 얼굴과 윤곽을 분석하고 사진 회전을 초기화합니다. 실행 취소로 되돌릴 수 있습니다.\n\n빈 프레임을 누르면 사진을 넣을 수 있습니다. 사진을 한 손가락으로 이동하고 두 손가락으로 확대·회전하세요. 하단 손잡이를 밀면 도구 높이를 바꿀 수 있습니다.")},confirmButton={TextButton(onClick={showHelp=false}){Text("확인")}})
 if(confirmLayout>=0)AlertDialog(onDismissRequest={confirmLayout=-1},title={Text("템플릿 변경")},text={Text("현재 레이어 배치를 새 템플릿으로 교체합니다. 실행 취소가 가능합니다.")},confirmButton={TextButton(onClick={templateIndex=confirmLayout;restore(project.copy(layers=studioTemplate(confirmLayout)));confirmLayout=-1}){Text("적용")}},dismissButton={TextButton(onClick={confirmLayout=-1}){Text("취소")}})
}
private fun saveWallpaper(context:Context,project:StudioProject,storage:StudioStorage){
 val resolver=context.contentResolver
 val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"Wallpaper_"+System.currentTimeMillis()+".png");put(MediaStore.Images.Media.MIME_TYPE,"image/png");put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/WallpaperStudio");put(MediaStore.Images.Media.IS_PENDING,1)}
 val uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:error("저장 실패")
 try{
 storage.clearPreviewCache()
 val bitmap=renderStudio(project,1440,3120,{null},releasePhotos=true,exportPhoto=storage::exportBitmap)
 try{resolver.openOutputStream(uri)?.use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}?:error("저장 실패")}finally{bitmap.recycle()}
 resolver.update(uri,ContentValues().apply{put(MediaStore.Images.Media.IS_PENDING,0)},null,null)
 }catch(e:Throwable){resolver.delete(uri,null,null);if(e is OutOfMemoryError)throw java.io.IOException("메모리가 부족합니다",e);throw e}
}

