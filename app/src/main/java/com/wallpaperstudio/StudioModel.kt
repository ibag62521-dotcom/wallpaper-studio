package com.wallpaperstudio
import android.graphics.Color
import java.util.UUID
import org.json.JSONObject
import org.json.JSONArray

data class StudioLayer(
 val id:String=UUID.randomUUID().toString(),val kind:String="photo",val shape:Int=0,
 val vertices:List<Pair<Float,Float>> = emptyList(),
 val extraContours:List<List<Pair<Float,Float>>> = emptyList(),val photoBounds:List<Float> = emptyList(),
 val cx:Float=.5f,val cy:Float=.5f,val w:Float=.65f,val h:Float=.30f,val rotation:Float=0f,
 val photo:String="",val zoom:Float=1f,val px:Float=0f,val py:Float=0f,val photoRotation:Float=0f,val mirrorPhoto:Boolean=false,
 val brightness:Float=0f,val contrast:Float=1f,val saturation:Float=1f,
 val border:Float=4f,val borderColor:Int=Color.BLACK,val fill:Int=Color.WHITE,
 val opacity:Float=1f,val hidden:Boolean=false,val locked:Boolean=false,
 val text:String="이름",val font:String="sans-serif",val fontSize:Float=65f,val textColor:Int=Color.BLACK,
 val spacing:Float=0f,val bold:Boolean=false,val italic:Boolean=false,val outline:Float=0f,val shadow:Float=0f,
 val vertical:Boolean=false,val tail:Float=.3f,val tailSide:Int=0,val tailLean:Float=.05f
)
data class StudioProject(val layers:List<StudioLayer> = emptyList(),val bg:Int=0xffeeecec.toInt(),val bg2:Int=Color.WHITE,val gradient:Boolean=false,val backgroundPhoto:String="",val bgZoom:Float=1f,val bgX:Float=0f,val bgY:Float=0f,val bgRotation:Float=0f)

val shapeNames=listOf("직사각형","정사각형","둥근 사각형","원형","타원형","하트","별","육각형","마름모","사다리꼴","평행사변형","삼각형","아치형","폴라로이드","필름형","찢어진 종이","자유 다각형")
val templateNames=listOf("세로 4컷","2×2 격자","강조형","비대칭","사선 만화형","자유 배치형","다이내믹 컷형","역방향","교차","중앙 집중","지그재그","주인공 강조","다이아몬드","비대칭 분할","대각선 강조")
private val templatePoints=listOf(
listOf("5,25 95,25 95,61 5,61","5,64 95,64 95,100 5,100","5,103 95,103 95,139 5,139","5,142 95,142 95,178 5,178"),
listOf("5,25 49,25 49,100 5,100","51,25 95,25 95,100 51,100","5,102 49,102 49,178 5,178","51,102 95,102 95,178 51,178"),
listOf("5,25 95,25 95,94 5,94","5,97 49,97 49,137 5,137","51,97 95,97 95,137 51,137","5,140 95,140 95,178 5,178"),
listOf("5,25 58,25 58,130 5,130","61,25 95,25 95,76 61,76","61,79 95,79 95,130 61,130","5,133 95,133 95,178 5,178"),
listOf("5,25 95,25 95,56 5,71","5,74 95,59 95,99 5,112","5,115 95,102 95,140 5,152","5,155 95,143 95,178 5,178"),
listOf("8,25 60,20 65,78 13,83","40,68 91,75 85,125 34,118","8,117 53,111 60,158 15,164","43,151 95,145 95,194 48,198"),
listOf("5,38 44,32 54,103 5,109","46,32 95,25 95,97 56,103","5,111 49,105 37,174 5,178","51,105 95,99 95,169 39,174"),
listOf("5,25 54,32 44,103 5,97","56,32 95,38 95,109 46,103","5,99 49,105 61,174 5,169","51,105 95,111 95,178 63,174"),
listOf("5,30 42,24 54,98 5,109","44,24 95,31 95,89 56,98","5,111 54,100 66,174 5,169","56,100 95,91 95,179 68,174"),
listOf("5,25 48,25 48,100 5,79","50,25 95,25 95,79 50,100","5,81 48,102 48,178 5,178","50,102 95,81 95,178 50,178"),
listOf("5,25 95,25 95,58 5,72","5,74 95,60 95,112 5,94","5,96 95,114 95,138 5,151","5,153 95,140 95,178 5,178"),
listOf("5,25 61,25 44,178 5,178","63,25 95,25 95,72 58,77","58,79 95,74 95,122 51,116","51,118 95,124 95,178 46,178"),
listOf("5,25 95,25 50,76","5,28 48,78 48,128 5,175","95,28 52,78 52,128 95,175","5,178 50,130 95,178"),
listOf("5,25 35,31 44,92 5,107","37,31 95,25 95,79 46,92","5,109 65,88 54,178 5,178","67,88 95,81 95,178 56,178"),
listOf("5,25 95,25 95,53 5,91","5,93 49,75 40,123 5,138","51,74 95,55 95,103 42,122","5,140 95,105 95,178 5,178"))
fun panelFromPoints(points:List<Pair<Float,Float>>):StudioLayer {
 val left=points.minOf{it.first};val right=points.maxOf{it.first};val top=points.minOf{it.second};val bottom=points.maxOf{it.second}
 val w=(right-left).coerceAtLeast(.01f);val h=(bottom-top).coerceAtLeast(.01f)
 return StudioLayer(shape=16,cx=(left+right)/2,cy=(top+bottom)/2,w=w,h=h,vertices=points.map{(it.first-left)/w to (it.second-top)/h})
}
fun studioTemplate(index:Int):List<StudioLayer> = templatePoints[index].map { s -> panelFromPoints(s.split(" ").map { pt -> pt.split(",").let { it[0].toFloat()/100f to it[1].toFloat()/217f } }) }
fun StudioLayer.toJson():JSONObject = JSONObject().apply {
put("id",id)
put("kind",kind)
put("shape",shape)
put("cx",cx)
put("cy",cy)
put("w",w)
put("h",h)
put("rotation",rotation)
put("photo",photo)
put("zoom",zoom)
put("px",px)
put("py",py)
put("photoRotation",photoRotation)
put("mirrorPhoto",mirrorPhoto)
put("brightness",brightness)
put("contrast",contrast)
put("saturation",saturation)
put("border",border)
put("borderColor",borderColor)
put("fill",fill)
put("opacity",opacity)
put("hidden",hidden)
put("locked",locked)
put("text",text)
put("font",font)
put("fontSize",fontSize)
put("textColor",textColor)
put("spacing",spacing)
put("bold",bold)
put("italic",italic)
put("outline",outline)
put("shadow",shadow)
put("vertical",vertical)
put("tail",tail)
put("tailSide",tailSide)
put("tailLean",tailLean)
 put("vertices",JSONArray().apply { vertices.forEach{put(JSONArray().put(it.first).put(it.second))} })
 put("extraContours",JSONArray().apply{extraContours.forEach{contour->put(JSONArray().apply{contour.forEach{put(JSONArray().put(it.first).put(it.second))}})}})
 put("photoBounds",JSONArray().apply{photoBounds.forEach{put(it)}})
}
fun layerFromJson(j:JSONObject):StudioLayer = StudioLayer(
id=j.optString("id",StudioLayer().id),
kind=j.optString("kind",StudioLayer().kind),
shape=j.optInt("shape",StudioLayer().shape),
cx=j.optDouble("cx",StudioLayer().cx.toDouble()).toFloat(),
cy=j.optDouble("cy",StudioLayer().cy.toDouble()).toFloat(),
w=j.optDouble("w",StudioLayer().w.toDouble()).toFloat(),
h=j.optDouble("h",StudioLayer().h.toDouble()).toFloat(),
rotation=j.optDouble("rotation",StudioLayer().rotation.toDouble()).toFloat(),
photo=j.optString("photo",StudioLayer().photo),
zoom=j.optDouble("zoom",StudioLayer().zoom.toDouble()).toFloat(),
px=j.optDouble("px",StudioLayer().px.toDouble()).toFloat(),
py=j.optDouble("py",StudioLayer().py.toDouble()).toFloat(),
photoRotation=j.optDouble("photoRotation",StudioLayer().photoRotation.toDouble()).toFloat(),
mirrorPhoto=j.optBoolean("mirrorPhoto",false),
brightness=j.optDouble("brightness",StudioLayer().brightness.toDouble()).toFloat(),
contrast=j.optDouble("contrast",StudioLayer().contrast.toDouble()).toFloat(),
saturation=j.optDouble("saturation",StudioLayer().saturation.toDouble()).toFloat(),
border=j.optDouble("border",StudioLayer().border.toDouble()).toFloat(),
borderColor=j.optInt("borderColor",StudioLayer().borderColor),
fill=j.optInt("fill",StudioLayer().fill),
opacity=j.optDouble("opacity",StudioLayer().opacity.toDouble()).toFloat(),
hidden=j.optBoolean("hidden",StudioLayer().hidden),
locked=j.optBoolean("locked",StudioLayer().locked),
text=j.optString("text",StudioLayer().text),
font=j.optString("font",StudioLayer().font),
fontSize=j.optDouble("fontSize",StudioLayer().fontSize.toDouble()).toFloat(),
textColor=j.optInt("textColor",StudioLayer().textColor),
spacing=j.optDouble("spacing",StudioLayer().spacing.toDouble()).toFloat(),
bold=j.optBoolean("bold",StudioLayer().bold),
italic=j.optBoolean("italic",StudioLayer().italic),
outline=j.optDouble("outline",StudioLayer().outline.toDouble()).toFloat(),
shadow=j.optDouble("shadow",StudioLayer().shadow.toDouble()).toFloat(),
vertical=j.optBoolean("vertical",StudioLayer().vertical),
tail=j.optDouble("tail",.3).toFloat(),
tailSide=j.optInt("tailSide",0).coerceIn(0,3),
tailLean=j.optDouble("tailLean",.05).toFloat(),
extraContours=j.optJSONArray("extraContours")?.let{a->(0 until a.length()).map{index->a.getJSONArray(index).let{b->(0 until b.length()).map{b.getJSONArray(it).let{p->p.getDouble(0).toFloat() to p.getDouble(1).toFloat()}}}}}?:emptyList(),
photoBounds=j.optJSONArray("photoBounds")?.let{a->(0 until a.length()).map{a.getDouble(it).toFloat()}}?:emptyList(),
vertices=j.optJSONArray("vertices")?.let{a->(0 until a.length()).map{a.getJSONArray(it).let{p->p.getDouble(0).toFloat() to p.getDouble(1).toFloat()}}}?:emptyList())
fun StudioProject.toJson():JSONObject=JSONObject().put("bg",bg).put("bg2",bg2).put("gradient",gradient).put("backgroundPhoto",backgroundPhoto).put("bgZoom",bgZoom).put("bgX",bgX).put("bgY",bgY).put("bgRotation",bgRotation).put("layers",JSONArray().apply{layers.forEach{put(it.toJson())}})
fun projectFromJson(j:JSONObject):StudioProject=StudioProject(j.getJSONArray("layers").let{a->(0 until a.length()).map{layerFromJson(a.getJSONObject(it))}},j.optInt("bg",0xffeeecec.toInt()),j.optInt("bg2",Color.WHITE),j.optBoolean("gradient"),j.optString("backgroundPhoto"),j.optDouble("bgZoom",1.0).toFloat(),j.optDouble("bgX",0.0).toFloat(),j.optDouble("bgY",0.0).toFloat(),j.optDouble("bgRotation",0.0).toFloat())
