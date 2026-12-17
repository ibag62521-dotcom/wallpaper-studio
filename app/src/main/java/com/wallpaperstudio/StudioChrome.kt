package com.wallpaperstudio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue=Color(0xFF0066D6)
private val Ink=Color(0xFF1C1C1E)
private val StudioColors=lightColorScheme(
 primary=Blue,onPrimary=Color.White,primaryContainer=Color(0xFFDDEEFF),onPrimaryContainer=Color(0xFF004699),
 secondary=Color(0xFF595960),secondaryContainer=Color(0xFFE9F2FF),onSecondaryContainer=Ink,
 background=Color(0xFFF2F2F7),onBackground=Ink,surface=Color(0xFFFFFFFF),onSurface=Ink,
 surfaceVariant=Color(0xFFE5E5EA),onSurfaceVariant=Color(0xFF636366),outline=Color(0xFFC7C7CC)
)
@Composable fun StudioTheme(content:@Composable ()->Unit){MaterialTheme(colorScheme=StudioColors,content=content)}
val studioTabNames=listOf("템플릿","사진","프레임","글자","만화","배경","레이어","저장")
private val tabIcons=listOf("grid","photo","frame","text","burst","background","layers","save")
val studioTabDescriptions=listOf("만화 컷과 콜라주 배치를 골라 보세요.","사진을 추가하고 구도와 색감을 조절하세요.","프레임 모양, 경계와 간격을 편집하세요.","이름과 문구의 서체, 색상, 위치를 조절하세요.","말풍선, 집중선과 장식을 추가하세요.","색상과 배경 사진을 설정하세요.","요소의 순서, 표시 및 잠금을 관리하세요.","작업과 사용자 템플릿을 저장하거나 불러오세요.")

@Composable fun StudioGlyph(name:String,modifier:Modifier=Modifier.size(22.dp),color:Color=LocalContentColor.current){
 Canvas(modifier){
 val u=size.minDimension/24f
 val width=1.7f*u
 fun p(x:Float,y:Float)=Offset(x*u,y*u)
 fun line(x:Float,y:Float,x2:Float,y2:Float){drawLine(color,p(x,y),p(x2,y2),strokeWidth=width,cap=StrokeCap.Round)}
 fun poly(vararg xy:Float){val q=Path();xy.toList().chunked(2).forEachIndexed{i,a->if(i==0)q.moveTo(a[0]*u,a[1]*u)else q.lineTo(a[0]*u,a[1]*u)};drawPath(q,color,style=Stroke(width,cap=StrokeCap.Round))}
 fun rect(x:Float,y:Float,w:Float,h:Float){drawRect(color,p(x,y),Size(w*u,h*u),style=Stroke(width))}
 fun circle(x:Float,y:Float,r:Float){drawCircle(color,r*u,p(x,y),style=Stroke(width))}
 when(name){
 "bubble"->poly(3f,4f,21f,4f,21f,16f,13f,16f,7f,21f,7f,16f,3f,16f,3f,4f)
 "grid"->{for(x in listOf(3f,13f))for(y in listOf(3f,13f))rect(x,y,8f,8f)}
 "photo"->{rect(3f,4f,18f,16f);circle(8f,9f,1.6f);poly(4f,18f,10f,12f,14f,16f,17f,13f,20f,17f)}
 "frame"->{rect(4f,4f,16f,16f);for(i in listOf(4f,20f))for(j in listOf(4f,20f))drawCircle(color,1.5f*u,p(i,j))}
 "text"->{line(4f,5f,20f,5f);line(12f,5f,12f,20f)}
 "burst"->{poly(12f,2f,15f,7f,21f,6f,19f,12f,22f,17f,15f,17f,12f,22f,9f,17f,3f,18f,5f,12f,2f,7f,9f,7f,12f,2f)}
 "background"->{rect(3f,3f,18f,18f);line(4f,13f,13f,4f);line(4f,20f,20f,4f);line(11f,20f,20f,11f)}
 "layers"->{poly(2f,8f,12f,3f,22f,8f,12f,13f,2f,8f);poly(2f,13f,12f,18f,22f,13f);poly(2f,18f,12f,23f,22f,18f)}
 "save"->{line(12f,3f,12f,15f);poly(7f,11f,12f,16f,17f,11f);poly(3f,16f,3f,21f,21f,21f,21f,16f)}
 "back"->{poly(13f,5f,5f,12f,13f,19f);line(5f,12f,21f,12f)}
 "undo"->{poly(10f,5f,4f,10f,10f,15f);val q=Path().apply{moveTo(4*u,10*u);lineTo(15*u,10*u);cubicTo(23*u,10*u,23*u,20*u,15*u,20*u)};drawPath(q,color,style=Stroke(width,cap=StrokeCap.Round))}
 "redo"->{poly(14f,5f,20f,10f,14f,15f);val q=Path().apply{moveTo(20*u,10*u);lineTo(9*u,10*u);cubicTo(1*u,10*u,1*u,20*u,9*u,20*u)};drawPath(q,color,style=Stroke(width,cap=StrokeCap.Round))}
 "more"->{for(y in listOf(5f,12f,19f))drawCircle(color,1.5f*u,p(12f,y))}
 "fit"->{poly(3f,9f,3f,3f,9f,3f);poly(15f,3f,21f,3f,21f,9f);poly(21f,15f,21f,21f,15f,21f);poly(9f,21f,3f,21f,3f,15f)}
 "plus"->{line(5f,12f,19f,12f);line(12f,5f,12f,19f)}
 "minus"->line(5f,12f,19f,12f)
 "ratio"->{rect(7f,3f,10f,18f)}
 "guide"->{rect(3f,3f,18f,18f);line(9f,3f,9f,21f);line(15f,3f,15f,21f);line(3f,9f,21f,9f);line(3f,15f,21f,15f)}
 "flip"->{poly(3f,8f,21f,8f,17f,4f);poly(21f,16f,3f,16f,7f,20f)}
 "rotate"->{drawArc(color,40f,280f,false,topLeft=p(4f,4f),size=Size(16*u,16*u),style=Stroke(width));poly(13f,2f,20f,4f,18f,11f)}
 else->circle(12f,12f,7f)
 }
 }
}
@Composable fun StudioIconAction(name:String,label:String,enabled:Boolean=true,onClick:()->Unit){
 IconButton(onClick=onClick,enabled=enabled,modifier=Modifier.size(44.dp).semantics{contentDescription=label}){
 StudioGlyph(name,color=if(enabled)MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha=.28f))
 }
}
@Composable fun StudioHeader(canUndo:Boolean,canRedo:Boolean,onBack:()->Unit,onUndo:()->Unit,onRedo:()->Unit,onHelp:()->Unit,onUpdate:()->Unit,onSave:()->Unit){
 var menu by remember{mutableStateOf(false)}
 Surface(color=Color.White.copy(alpha=.88f)){
 Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
 StudioIconAction("back","홈",onClick=onBack)
 Image(painterResource(R.drawable.studio_icon),null,Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)))
 Spacer(Modifier.width(7.dp))
 Column(Modifier.weight(1f)){
 Text("편집",fontSize=17.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
 Text("나만의 배경화면",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1)
 }
 StudioIconAction("undo","실행 취소",canUndo,onUndo)
 StudioIconAction("redo","다시 실행",canRedo,onRedo)
 Box{
 StudioIconAction("more","추가 메뉴"){menu=true}
 DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
 DropdownMenuItem(text={Text("편집 도움말")},onClick={menu=false;onHelp()})
 DropdownMenuItem(text={Text("작업 저장·불러오기")},onClick={menu=false;onSave()})
 DropdownMenuItem(text={Text("업데이트 확인")},onClick={menu=false;onUpdate()})
 }
 }
 }
 }
}
@Composable fun StudioSideTool(icon:String,label:String,active:Boolean=false,enabled:Boolean=true,onClick:()->Unit){
 Surface(onClick=onClick,enabled=enabled,shape=RoundedCornerShape(13.dp),color=if(active)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,shadowElevation=1.dp,modifier=Modifier.width(48.dp).heightIn(min=45.dp)){
 Column(Modifier.padding(horizontal=2.dp,vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)){
 StudioGlyph(icon,Modifier.size(20.dp),if(active)Blue else LocalContentColor.current)
 Text(label,fontSize=10.sp,lineHeight=12.sp,maxLines=2,color=if(active)Blue else LocalContentColor.current)
 }
 }
}
@Composable fun StudioTabs(selected:Int,onSelect:(Int)->Unit){
 Surface(Modifier.padding(horizontal=8.dp,vertical=4.dp),color=Color.White.copy(alpha=.9f),shadowElevation=2.dp,shape=RoundedCornerShape(26.dp)){
 BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=5.dp)){
 val itemWidth=maxOf(48.dp,(maxWidth-7.dp)/8)
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(1.dp)){
 studioTabNames.forEachIndexed{i,title->
 val active=i==selected
 val tint by animateColorAsState(if(active)MaterialTheme.colorScheme.primaryContainer else Color.Transparent,label="tab")
 Surface(onClick={onSelect(i)},shape=RoundedCornerShape(19.dp),color=tint,contentColor=if(active)Blue else MaterialTheme.colorScheme.onSurface,modifier=Modifier.width(itemWidth).height(52.dp).semantics{contentDescription=title}){
 Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
 StudioGlyph(tabIcons[i],Modifier.size(21.dp));Spacer(Modifier.height(4.dp));Text(title,fontSize=10.sp,fontWeight=if(active)FontWeight.SemiBold else FontWeight.Normal)
 }
 }
 }
 }
 }
 }
}
@Composable fun StudioPanelTitle(section:Int){
 Text(studioTabNames[section],style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
 Text(studioTabDescriptions[section],style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable fun StudioGuides(modifier:Modifier=Modifier){
 Canvas(modifier){
 for(i in 1..2){
 val x=size.width*i/3f;val y=size.height*i/3f
 drawLine(Color.Black.copy(alpha=.3f),Offset(x,0f),Offset(x,size.height),strokeWidth=3f)
 drawLine(Color.White.copy(alpha=.85f),Offset(x,0f),Offset(x,size.height),strokeWidth=1.5f)
 drawLine(Color.Black.copy(alpha=.3f),Offset(0f,y),Offset(size.width,y),strokeWidth=3f)
 drawLine(Color.White.copy(alpha=.85f),Offset(0f,y),Offset(size.width,y),strokeWidth=1.5f)
 }
 }
}
@Composable fun StudioModeCard(title:String,subtitle:String,glyph:String,onClick:()->Unit){
 Surface(onClick=onClick,shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.surface,tonalElevation=1.dp,shadowElevation=1.dp,modifier=Modifier.fillMaxWidth()){
 Row(Modifier.padding(17.dp),verticalAlignment=Alignment.CenterVertically){
 Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){StudioGlyph(glyph,color=Blue)}
 Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
 Text("›",fontSize=24.sp,color=Blue)
 }
 }
}

