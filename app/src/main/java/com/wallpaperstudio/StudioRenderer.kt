package com.wallpaperstudio
import android.graphics.*
import kotlin.math.*

fun studioPath(l:StudioLayer,w:Float,h:Float):Path {
 val p=Path();val side=min(w,h);val rect=if(l.shape==1||l.shape==3)RectF(-side/2,-side/2,side/2,side/2)else RectF(-w/2,-h/2,w/2,h/2)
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
 16->if(l.vertices.size>=3){p.fillType=Path.FillType.EVEN_ODD;poly(l.vertices);l.extraContours.filter{it.size>=3}.forEach{poly(it)}} else p.addRect(rect,Path.Direction.CW)
 else->p.addRect(rect,Path.Direction.CW)
 }
 return p
}
fun studioPhotoRect(l:StudioLayer):RectF {
 val w=l.w*1440f;val h=l.h*3120f
 if(l.photoBounds.size==4){val v=l.photoBounds;return RectF((v[0]-.5f)*w,(v[1]-.5f)*h,(v[2]-.5f)*w,(v[3]-.5f)*h)}
 return when(l.shape){13->RectF(-w*.44f,-h*.46f,w*.44f,h*.31f);14->RectF(-w*.46f,-h*.35f,w*.46f,h*.35f);else->RectF().also{studioPath(l,w,h).computeBounds(it,true)}}
}
fun renderStudio(project:StudioProject,width:Int,height:Int,photo:(String)->Bitmap?,selection:String?=null,releasePhotos:Boolean=false,exportPhoto:((String,Float,Float,Float)->Bitmap?)?=null):Bitmap{
 val b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
 try{
 val c=Canvas(b)
 c.scale(width/1440f,height/3120f)
 val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
 c.drawColor(project.bg)
 if(project.gradient){p.shader=LinearGradient(0f,0f,1440f,3120f,project.bg,project.bg2,Shader.TileMode.CLAMP);c.drawRect(0f,0f,1440f,3120f,p);p.shader=null}
 fun image(img:Bitmap,rect:RectF,zoom:Float=1f,x:Float=0f,y:Float=0f,rotation:Float=0f,mirror:Boolean=false){
 val scale=max(rect.width()/img.width,rect.height()/img.height)*zoom
 c.save();c.translate(rect.centerX()+x,rect.centerY()+y);c.rotate(rotation);c.scale(if(mirror)-scale else scale,scale);p.alpha=255;c.drawBitmap(img,-img.width/2f,-img.height/2f,p);c.restore()
 }
 fun load(key:String,rect:RectF,zoom:Float)=if(exportPhoto!=null)exportPhoto(key,rect.width(),rect.height(),zoom) else photo(key)
 if(project.backgroundPhoto.isNotEmpty())load(project.backgroundPhoto,RectF(0f,0f,1440f,3120f),project.bgZoom)?.let{try{image(it,RectF(0f,0f,1440f,3120f),project.bgZoom,project.bgX*1440f,project.bgY*3120f,project.bgRotation)}finally{if(releasePhotos)it.recycle()}}
 for(l in project.layers.filter{!it.hidden}){
 val w=l.w*1440f;val h=l.h*3120f;val alpha=(l.opacity*255).toInt().coerceIn(0,255)
 val rect=RectF(-w/2,-h/2,w/2,h/2);val path=studioPath(l,w,h)
 c.save();c.translate(l.cx*1440f,l.cy*3120f);c.rotate(l.rotation)
 if(alpha<255){val bounds=when(l.kind){"photo","shape"->RectF().also{path.computeBounds(it,true);it.inset(-l.border-2f,-l.border-2f)};"effect"->rect;else->null};c.saveLayerAlpha(bounds,alpha)}
 fun fillPath(color:Int){p.color=color;p.style=Paint.Style.FILL;c.drawPath(path,p)}
 fun strokePath(){if(l.border>0){p.color=l.borderColor;p.strokeWidth=l.border;p.style=Paint.Style.STROKE;c.drawPath(path,p);p.style=Paint.Style.FILL}}
 if(l.kind=="photo"||l.kind=="shape"){
 fillPath(l.fill)
 if(l.kind=="photo"&&l.photo.isNotEmpty())load(l.photo,studioPhotoRect(l),l.zoom)?.let{img->
 try{
 c.save();c.clipPath(path)
 val inner=studioPhotoRect(l)
 if(l.shape==13||l.shape==14)c.clipRect(inner)
 val matrix=ColorMatrix().apply{setSaturation(l.saturation)}
 val k=l.contrast;val t=(1-k)*128+l.brightness
 matrix.postConcat(ColorMatrix(floatArrayOf(k,0f,0f,0f,t,0f,k,0f,0f,t,0f,0f,k,0f,t,0f,0f,0f,1f,0f)))
 p.colorFilter=ColorMatrixColorFilter(matrix);image(img,inner,l.zoom,l.px*w,l.py*h,l.photoRotation,l.mirrorPhoto);p.colorFilter=null;c.restore()
 }finally{if(releasePhotos)img.recycle()}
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
 // Draw the body and tail separately in local coordinates, then union them.
 val body=Path();val bubble=Path();val bodyRect=RectF(rect)
 when(l.tailSide){0->bodyRect.bottom-=h*.18f;1->bodyRect.top+=h*.18f;2->bodyRect.left+=w*.18f;3->bodyRect.right-=w*.18f}
 when(l.shape){0,1->body.addOval(bodyRect,Path.Direction.CW)
 2->{for(i in 0 until 32){val a=2*PI*i/32;val rr=if(i%2==0).5 else .40;val x=bodyRect.centerX()+(cos(a)*bodyRect.width()*rr).toFloat();val y=bodyRect.centerY()+(sin(a)*bodyRect.height()*rr).toFloat();if(i==0)body.moveTo(x,y) else body.lineTo(x,y)};body.close()}
 else->body.addRoundRect(bodyRect,8f,8f,Path.Direction.CW)}
 val t=l.tail.coerceIn(.12f,.88f);val horizontal=l.tailSide<2
 val x=when(l.tailSide){2->bodyRect.left+bodyRect.width()*.12f;3->bodyRect.right-bodyRect.width()*.12f;else->bodyRect.left+bodyRect.width()*t}
 val y=when(l.tailSide){0->bodyRect.bottom-bodyRect.height()*.12f;1->bodyRect.top+bodyRect.height()*.12f;else->bodyRect.top+bodyRect.height()*t}
 val ex=when(l.tailSide){2->rect.left;3->rect.right;else->(x+l.tailLean*w).coerceIn(rect.left,rect.right)}
 val ey=when(l.tailSide){0->rect.bottom;1->rect.top;else->(y+l.tailLean*h).coerceIn(rect.top,rect.bottom)}
 if(l.shape==1){bubble.addCircle(x+(ex-x)*.62f,y+(ey-y)*.62f,min(w,h)*.055f,Path.Direction.CW);bubble.addCircle(ex,ey,min(w,h)*.028f,Path.Direction.CW);bubble.addPath(body)}
 else{val base=if(horizontal)w*.08f else h*.08f;bubble.moveTo(x-(if(horizontal)base else 0f),y-(if(horizontal)0f else base));bubble.lineTo(ex,ey);bubble.lineTo(x+(if(horizontal)base else 0f),y+(if(horizontal)0f else base));bubble.close();bubble.op(body,Path.Op.UNION)}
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
 if(alpha<255)c.restore();c.restore()
 }
 project.layers.firstOrNull{it.id==selection&&!it.hidden}?.let{l->
 val w=l.w*1440f;val h=l.h*3120f;c.save();c.translate(l.cx*1440f,l.cy*3120f);c.rotate(l.rotation)
 p.color=0xff3285eb.toInt();p.strokeWidth=5f;p.style=Paint.Style.STROKE;p.pathEffect=DashPathEffect(floatArrayOf(18f,10f),0f);c.drawPath(studioPath(l,w,h),p);p.pathEffect=null;p.style=Paint.Style.FILL
 if(l.shape==16)l.vertices.forEach{v->p.color=Color.WHITE;c.drawCircle((v.first-.5f)*w,(v.second-.5f)*h,15f,p);p.color=0xff3285eb.toInt();p.style=Paint.Style.STROKE;c.drawCircle((v.first-.5f)*w,(v.second-.5f)*h,15f,p);p.style=Paint.Style.FILL}
 c.restore()
 }
 return b
 }catch(t:Throwable){b.recycle();throw t}
}
