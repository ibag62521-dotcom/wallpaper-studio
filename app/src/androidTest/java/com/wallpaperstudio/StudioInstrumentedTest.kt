package com.wallpaperstudio
import androidx.compose.ui.test.*

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class StudioInstrumentedTest {
 @Test fun allTemplatesAndFrameShapesRender(){
   assertEquals(15,templateNames.size)
   assertEquals(17,shapeNames.size)
   for(i in templateNames.indices){
     val layers=studioTemplate(i)
     assertEquals(4,layers.size)
     val b=renderStudio(StudioProject(layers),144,312,{null})
     assertEquals(144,b.width);assertEquals(312,b.height);b.recycle()
   }
   for(i in shapeNames.indices){
     val layer=StudioLayer(shape=i,w=.6f,h=.3f,vertices=listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f))
     val bounds=RectF();studioPath(layer,864f,936f).computeBounds(bounds,true)
     assertTrue(bounds.width()>0f&&bounds.height()>0f)
     renderStudio(StudioProject(listOf(layer)),144,312,{null}).recycle()
   }
 }
 @Test fun splitMergeAndSerialization(){
   val l=StudioLayer(shape=6,w=.7f,h=.4f,rotation=15f,photo="example",zoom=1.8f,px=.12f)
   for(direction in 0..2){
     val pieces=splitStudioPanel(l,direction,10f)
     assertEquals(2,pieces.size)
     assertTrue(pieces.all{it.vertices.size>=3&&it.photoBounds.size==4&&it.photo==l.photo})
     val combined=mergePanels(pieces[0],pieces[1],12f)
     assertNotNull(combined)
     val project=StudioProject(listOf(combined!!))
     assertEquals(project,projectFromJson(JSONObject(project.toJson().toString())))
   }
 }
 @Test fun wallpaperPngHasExactDimensions(){
   val layer=StudioLayer(kind="photo",shape=0,photo="example",w=1f,h=1f,border=0f)
   val source=Bitmap.createBitmap(80,120,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.RED)}
   val bitmap=renderStudio(StudioProject(listOf(layer)),1440,3120,{source})
   try{
     assertEquals(1440,bitmap.width);assertEquals(3120,bitmap.height)
     assertEquals(Color.RED,bitmap.getPixel(720,1560))
     val out=ByteArrayOutputStream()
     assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out))
     val bytes=out.toByteArray()
     assertEquals(0x89,bytes[0].toInt() and 255)
     val options=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
     android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
     assertEquals(1440,options.outWidth);assertEquals(3120,options.outHeight)
   }finally{bitmap.recycle();source.recycle()}
 }
 @Test fun appStarts(){
   ActivityScenario.launch(MainActivity::class.java).use{scenario->
     scenario.onActivity{assertFalse(it.isFinishing)}
   }
 }
 @Test fun textBubbleEffectsAndBackgroundRender(){
   val layers=listOf(
     StudioLayer(kind="text",text="한글 日本語",bold=true,vertical=true,outline=2f,shadow=3f),
     StudioLayer(kind="bubble",shape=1,tailSide=2),
     StudioLayer(kind="bubble",shape=2,tailSide=3),
     StudioLayer(kind="effect",shape=0),StudioLayer(kind="effect",shape=1),StudioLayer(kind="effect",shape=2),
     StudioLayer(kind="shape",shape=6,hidden=true))
   val b=renderStudio(StudioProject(layers,gradient=true),144,312,{null})
   assertEquals(144,b.width);b.recycle()
 }
 @Test fun photoMirrorChangesPixelsAndPersists(){
   val source=Bitmap.createBitmap(144,312,Bitmap.Config.ARGB_8888)
   val canvas=android.graphics.Canvas(source)
   val paint=android.graphics.Paint().apply{color=Color.RED}
   canvas.drawRect(0f,0f,72f,312f,paint)
   paint.color=Color.BLUE;canvas.drawRect(72f,0f,144f,312f,paint)
   val layer=StudioLayer(kind="photo",photo="example",w=1f,h=1f,border=0f,mirrorPhoto=true)
   val project=StudioProject(listOf(layer))
   val result=renderStudio(project,144,312,{source})
   try{
     assertEquals(Color.BLUE,result.getPixel(24,156))
     assertEquals(Color.RED,result.getPixel(120,156))
     assertEquals(project,projectFromJson(JSONObject(project.toJson().toString())))
   }finally{result.recycle();source.recycle()}
 }

 @Test fun focusOnRightAndMirror(){
   val image=Bitmap.createBitmap(400,200,Bitmap.Config.ARGB_8888)
   image.eraseColor(Color.WHITE)
   android.graphics.Canvas(image).drawRect(300f,60f,370f,140f,android.graphics.Paint().apply{color=Color.BLACK})
   val layer=StudioLayer(w=1f,h=1440f/3120f,shape=0)
   val result=autoFit(layer,image)
   assertTrue(result.px < -.25f)
   assertTrue(result.zoom in 1f..1.85f)
   assertTrue(fitFocus(layer.copy(mirrorPhoto=true),400,200,sceneFocus(image),false).px > .25f)
   assertEquals(Color.BLACK,image.getPixel(330,100))
   image.recycle()
 }
 @Test fun flatSceneAndFaceBounds(){
   val image=Bitmap.createBitmap(200,400,Bitmap.Config.ARGB_8888)
   val layer=StudioLayer(w=1f,h=1440f/3120f,shape=0)
   val neutral=fitFocus(layer,200,400,sceneFocus(image),false)
   assertEquals(1f,neutral.zoom,.001f)
   assertEquals(0f,neutral.py,.001f)
   val portrait=fitFocus(layer,200,400,RectF(.4f,.1f,.6f,.2f),true)
   assertTrue(portrait.py>0f && portrait.zoom>1f)
   image.recycle()
 }
}

@RunWith(AndroidJUnit4::class)
class PlacementTest {
 @Test fun selectedFirstWithoutChangingGeometry(){
   val frames=studioTemplate(6)
   val result=StudioProject(frames).fillFrames(frames.last().id,listOf("first","second"))
   assertEquals(frames,result.layers.map{it.copy(photo="")})
   assertEquals("first",result.layers.last().photo)
   assertEquals("second",result.layers.first().photo)
 }
 @Test fun ignoreOverflowHiddenLockedAndNonPhotos(){
   val p=StudioProject(listOf(StudioLayer(locked=true),StudioLayer(hidden=true),StudioLayer(kind="text"),StudioLayer(photo="keep"),StudioLayer()))
   val after=p.fillFrames(null,listOf("one","two"))
   assertEquals(p.layers.take(4),after.layers.take(4))
   assertEquals(5,after.layers.size)
   assertEquals("one",after.layers.last().photo)
   assertEquals(after,after.fillFrames(null,listOf("overflow")))
   assertEquals(StudioProject(),StudioProject().fillFrames(null,listOf("extra")))
 }
 @Test fun dragOrderAndLockedLayer(){
   val p=StudioProject(listOf(StudioLayer(),StudioLayer(locked=true),StudioLayer()))
   assertEquals(p,p.reorder(p.layers[1].id,1))
   assertEquals(p.layers.first(),p.reorder(p.layers.first().id,10).layers.last())
 }
}

@RunWith(AndroidJUnit4::class)
class EditorNavigationTest {
 @get:org.junit.Rule val ui=androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()
 @Test fun openAllTools(){
    ui.onNodeWithText("만화형 배경화면").performClick()
    for(title in listOf("사진","프레임","글자","만화","배경","레이어","저장","템플릿")){
       ui.onNodeWithContentDescription(title).performScrollTo().performClick()
       ui.waitForIdle()
    }
    ui.onNodeWithText("배경화면 만들기").assertExists()
 }
}
