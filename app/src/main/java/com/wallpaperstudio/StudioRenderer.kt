package com.wallpaperstudio
import android.graphics.*
import kotlin.math.*

fun studioPath(l:StudioLayer,w:Float,h:Float):Path {
 val p=Path();val rect=RectF(-w/2,-h/2,w/2,h/2)
 fun point(x:Float,y:Float)=((x-.5f)*w) to ((y-.5f)*h)
 fun poly(points:List<Pair<Float,Float>>){points.map{point(it.first,it.second)}.forEachIndexed{i,v->if(i==0)p.moveTo(v.first,v.second) else p.lineTo(v.first,v.second)};p.close()}
 fun pts(vararg f:Float)=f.toList().chunked(2).map{it[0] to it[1]}
 fun regular(n:Int,star:Boolean=false)=List(if(star)n*2 else n){i->val a=2*PI*i/(if(star)n*2 else n)-PI/2;val radius=if(star&&i%2==1).22 else .5;(.5+radius*cos(a)).toFloat() to (.5+radius*sin(a)).toFloat()}
 when(l.shape){
 2->p.addRoundRect(rect,min(w,h)*.15f,min(w,h)*.15f,Path.Direction.CW)
 3,4->p.addOval(rect,Path.Direction.CW)
 5->{p.moveTo(0f,h*.5f);p.cubicTo(-w*.8f,-h*.05f,-w*.45f,-h*.8f,0f,-h*.2f);p.cubicTo(w*.45f,-h*.8f,w*.8f,-h*.05f,0f,h*.5f);p.close()}
 6->poly(regular(5,true))
 7->poly(regular(6))
 8->poly(pts(.5f,0f,1f,.5f,.5f,1f,0f,.5f))
 9->poly(pts(.23f,0f,.77f,0f,1f,1f,0f,1f))
 10->poly(pts(.22f,0f,1f,0f,.78f,1f,0f,1f))
 11->poly(pts(.5f,0f,1f,1f,0f,1f))
 12->{p.moveTo(-w/2,h/2);p.lineTo(-w/2,0f);p.arcTo(RectF(-w/2,-h/2,w/2,h/2),180f,180f,false);p.lineTo(w/2,h/2);p.close()}
 15->poly(pts(0f,.04f,.12f,0f,.25f,.05f,.40f,.01f,.58f,.06f,.73f,0f,.88f,.05f,1f,.01f,.96f,.23f,1f,.41f,.94f,.58f,1f,.79f,.95f,1f,.78f,.95f,.61f,1f,.44f,.95f,.25f,1f,.12f,.94f,0f,.99f,.05f,.74f,0f,.5f,.05f,.27f))
 16->if(l.vertices.size>=3)poly(l.vertices) else p.addRect(rect,Path.Direction.CW)
 else->p.addRect(rect,Path.Direction.CW)
 }
 return p
}
fun renderStudio(project:StudioProject,width:Int,height:Int,photo:(String)->Bitmap?,selection:String?=null):Bitmap{
 val b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);val c=Canvas(b)
 c.scale(width/1440f,height/3120f)
 val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 c.drawColor(project.bg)
 if(project.gradient){p.shader=LinearGradient(0f,0f,1440f,3120f,project.bg,project.bg2,Shader.TileMode.CLAMP);c.drawRect(0f,0f,1440f,3120f,p);p.shader=null}
 fun image(img:Bitmap,rect:RectF,zoom:Float=1f,x:Float=0f,y:Float=0f,rotation:Float=0f){
 val scale=max(rect.width()/img.width,rect.height()/img.height)*zoom
 c.save();c.translate(rect.centerX()+x,rect.centerY()+y);c.rotate(rotation);c.scale(scale,scale);c.drawBitmap(img,-img.width/2f,-img.height/2f,p);c.restore()
 }
 if(project.backgroundPhoto.isNotEmpty())photo(project.backgroundPhoto)?.let{image(it,RectF(0f,0f,1440f,3120f),project.bgZoom,project.bgX*1440f,project.bgY*3120f,project.bgRotation)}
 for(l in project.layers.filter{!it.hidden}){
 val w=l.w*1440f;val h=l.h*3120f;val alpha=(l.opacity*255).toInt().coerceIn(0,255)
 c.save();c.translate(l.cx*1440f,l.cy*3120f);c.rotate(l.rotation);c.saveLayerAlpha(-w*2,-h*2,w*2,h*2,alpha)
 val rect=RectF(-w/2,-h/2,w/2,h/2);val path=studioPath(l,w,h)
 fun fillPath(color:Int){p.color=color;p.style=Paint.Style.FILL;c.drawPath(path,p)}
 fun strokePath(){if(l.border>0){p.color=l.borderColor;p.strokeWidth=l.border;p.style=Paint.Style.STROKE;c.drawPath(path,p);p.style=Paint.Style.FILL}}
 if(l.kind=="photo"||l.kind=="shape"){
 fillPath(l.fill)
 if(l.kind=="photo"&&l.photo.isNotEmpty())photo(l.photo)?.let{img->
 c.save();c.clipPath(path)
 val inner=when(l.shape){13->RectF(rect.left+w*.06f,rect.top+h*.04f,rect.right-w*.06f,rect.bottom-h*.19f);14->RectF(rect.left+w*.04f,rect.top+h*.15f,rect.right-w*.04f,rect.bottom-h*.15f);else->rect}
 c.clipRect(inner)
 val matrix=ColorMatrix().apply{setSaturation(l.saturation)}
 val k=l.contrast;val t=(1-k)*128+l.brightness
 matrix.postConcat(ColorMatrix(floatArrayOf(k,0f,0f,0f,t,0f,k,0f,0f,t,0f,0f,k,0f,t,0f,0f,0f,1f,0f)))
 p.colorFilter=ColorMatrixColorFilter(matrix);image(img,inner,l.zoom,l.px*w,l.py*h,l.photoRotation);p.colorFilter=null;c.restore()
 }
 if(l.shape==14){p.color=l.borderColor;for(i in 0..7){val x=rect.left+w*(i+.3f)/8;c.drawRect(x,rect.top+h*.04f,x+w*.07f,rect.top+h*.1f,p);c.drawRect(x,rect.bottom-h*.1f,x+w*.07f,rect.bottom-h*.04f,p)}}
 strokePath()
 }else if(l.kind=="effect"){
 c.save();c.clipRect(rect);p.color=l.textColor;p.strokeWidth=l.border.coerceAtLeast(2f)
 when(l.shape){
 0->for(i in 0 until 48){val a=i*2*PI/48;c.drawLine((cos(a)*w*.22).toFloat(),(sin(a)*h*.22).toFloat(),(cos(a)*w).toFloat(),(sin(a)*h).toFloat(),p)}
 1->for(i in 0..30){val y=rect.top+h*i/30;c.drawLine(rect.left,y,rect.right,y-h*.16f,p)}
 else->for(i in 0..18)for(j in 0..24)c.drawCircle(rect.left+w*i/18,rect.top+h*j/24,min(w,h)/90,p)
 };c.restore()
 }else{
 if(l.kind=="bubble"){
 val bubble=Path();when(l.shape){0,1->bubble.addOval(RectF(rect.left,rect.top,rect.right,rect.bottom-h*.18f),Path.Direction.CW)
 2->{for(i in 0 until 32){val a=2*PI*i/32;val rr=if(i%2==0).5 else .40;val x=(cos(a)*w*rr).toFloat();val y=(sin(a)*h*rr*.8).toFloat();if(i==0)bubble.moveTo(x,y) else bubble.lineTo(x,y)};bubble.close()}
 else->bubble.addRoundRect(RectF(rect.left,rect.top,rect.right,rect.bottom-h*.18f),8f,8f,Path.Direction.CW)}
 if(l.shape==1){bubble.addCircle(l.tail*w-w/2,h*.43f,h*.055f,Path.Direction.CW);bubble.addCircle(l.tail*w-w/2-10f,h*.52f,h*.027f,Path.Direction.CW)}
 else{val tx=l.tail*w-w/2;bubble.moveTo(tx-w*.09f,h*.24f);bubble.lineTo(tx+w*.05f,h*.5f);bubble.lineTo(tx+w*.09f,h*.24f);bubble.close()}
 p.color=l.fill;c.drawPath(bubble,p);if(l.border>0){p.style=Paint.Style.STROKE;p.strokeWidth=l.border;p.color=l.borderColor;c.drawPath(bubble,p);p.style=Paint.Style.FILL}
 }
 p.typeface=Typeface.create(l.font,(if(l.bold)Typeface.BOLD else 0) or (if(l.italic)Typeface.ITALIC else 0));p.textSize=l.fontSize;p.color=l.textColor
 val lines=if(l.vertical)l.text.codePoints().toArray().map{String(Character.toChars(it))} else l.text.split("\n")
 fun drawLine(s:String,y:Float){
 val chars=s.codePoints().toArray().map{String(Character.toChars(it))};val total=chars.sumOf{p.measureText(it).toDouble()}.toFloat()+l.spacing*(chars.size-1).coerceAtLeast(0)
 var x=-total/2
 for(ch in chars){if(l.outline>0){p.color=l.borderColor;p.style=Paint.Style.STROKE;p.strokeWidth=l.outline*2;c.drawText(ch,x,y,p);p.style=Paint.Style.FILL};p.color=l.textColor;if(l.shadow>0)p.setShadowLayer(l.shadow,l.shadow/2,l.shadow/2,Color.BLACK);c.drawText(ch,x,y,p);p.clearShadowLayer();x+=p.measureText(ch)+l.spacing}
 }
 lines.forEachIndexed{i,s->drawLine(s,(i-(lines.size-1)/2f)*l.fontSize*1.15f-(p.ascent()+p.descent())/2)}
 }
 c.restore();c.restore()
 }
 project.layers.firstOrNull{it.id==selection&&!it.hidden}?.let{l->
 val w=l.w*1440f;val h=l.h*3120f;c.save();c.translate(l.cx*1440f,l.cy*3120f);c.rotate(l.rotation)
 p.color=0xff3285eb.toInt();p.strokeWidth=5f;p.style=Paint.Style.STROKE;p.pathEffect=DashPathEffect(floatArrayOf(18f,10f),0f);c.drawPath(studioPath(l,w,h),p);p.pathEffect=null;p.style=Paint.Style.FILL
 if(l.shape==16)l.vertices.forEach{v->p.color=Color.WHITE;c.drawCircle((v.first-.5f)*w,(v.second-.5f)*h,15f,p);p.color=0xff3285eb.toInt();p.style=Paint.Style.STROKE;c.drawCircle((v.first-.5f)*w,(v.second-.5f)*h,15f,p);p.style=Paint.Style.FILL}
 c.restore()
 }
 return b
}
