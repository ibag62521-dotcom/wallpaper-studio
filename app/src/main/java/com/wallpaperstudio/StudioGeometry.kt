package com.wallpaperstudio

import android.graphics.PathMeasure
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Matrix
import java.util.UUID
import kotlin.math.*

/** Geometry is stored in normalized layer coordinates; rotation uses physical pixels. */
fun layerPolygon(layer:StudioLayer):List<Pair<Float,Float>> {
 if(layer.shape==16&&layer.vertices.size>=3)return layer.vertices
 if(layer.shape==0||layer.shape==13||layer.shape==14)return listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f)
 val w=layer.w*1440f;val h=layer.h*3120f
 return contoursOf(studioPath(layer,w,h)).firstOrNull()?.map{(it.first/w+.5f) to (it.second/h+.5f)} ?: listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f)
}
fun localToWorld(l:StudioLayer,p:Pair<Float,Float>):Pair<Float,Float>{
 val x=(p.first-.5f)*l.w*1440f;val y=(p.second-.5f)*l.h*3120f
 val a=l.rotation*PI/180
 return (l.cx*1440f+x*cos(a).toFloat()-y*sin(a).toFloat()) to (l.cy*3120f+x*sin(a).toFloat()+y*cos(a).toFloat())
}
fun worldToLocal(l:StudioLayer,p:Pair<Float,Float>):Pair<Float,Float>{
 val x=p.first-l.cx*1440f;val y=p.second-l.cy*3120f
 val a=-l.rotation*PI/180
 return ((x*cos(a)-y*sin(a)).toFloat()/(l.w*1440f)+.5f) to ((x*sin(a)+y*cos(a)).toFloat()/(l.h*3120f)+.5f)
}
fun nearestVertex(l:StudioLayer,x:Float,y:Float):Int{
 val vertices=layerPolygon(l)
 return vertices.indices.minByOrNull { i->val p=localToWorld(l,vertices[i]);hypot(p.first-x,p.second-y) }?:0
}
fun adjustEdge(l:StudioLayer,index:Int,shift:Float,angle:Float):StudioLayer{
 val pts=layerPolygon(l)
 val i=index.mod(pts.size);val j=(i+1)%pts.size
 val a=localToWorld(l,pts[i]);val b=localToWorld(l,pts[j])
 val dx=b.first-a.first;val dy=b.second-a.second;val len=hypot(dx,dy).coerceAtLeast(1f)
 val mx=(a.first+b.first)/2;val my=(a.second+b.second)/2
 val t=angle*PI/180
 fun transform(p:Pair<Float,Float>):Pair<Float,Float>{
 val x=p.first-mx;val y=p.second-my
 return worldToLocal(l,(mx+(x*cos(t)-y*sin(t)).toFloat()-dy*shift/len) to (my+(x*sin(t)+y*cos(t)).toFloat()+dx*shift/len))
 }
 return l.copy(shape=16,vertices=pts.mapIndexed{k,p->when(k){i->transform(a);j->transform(b);else->p}})
}
/** Align an edge to the closest edge on an adjacent layer at a chosen pixel gap. */
fun alignEdge(l:StudioLayer,index:Int,others:List<StudioLayer>,gap:Float):StudioLayer{
 val pts=layerPolygon(l);val i=index.mod(pts.size);val j=(i+1)%pts.size
 val a=localToWorld(l,pts[i]);val b=localToWorld(l,pts[j])
 val midX=(a.first+b.first)/2;val midY=(a.second+b.second)/2
 val edges=others.filter{it.id!=l.id&&!it.hidden&&(it.kind=="photo"||it.kind=="shape")}.flatMap{other->
 val p=layerPolygon(other).map{localToWorld(other,it)}
 p.indices.map{k->p[k] to p[(k+1)%p.size]}
 }.filter{(u,v)->hypot(v.first-u.first,v.second-u.second)>1f}
 val best=edges.minByOrNull{(u,v)->val dx=v.first-u.first;val dy=v.second-u.second;val t=((midX-u.first)*dx+(midY-u.second)*dy)/(dx*dx+dy*dy);val s=t.coerceIn(0f,1f);hypot(midX-u.first-s*dx,midY-u.second-s*dy)}?:return l
 val u=best.first;val v=best.second
 val dx=v.first-u.first;val dy=v.second-u.second;val length=hypot(dx,dy)
 var nx=-dy/length;var ny=dx/length
 if((l.cx*1440f-u.first)*nx+(l.cy*3120f-u.second)*ny<0){nx=-nx;ny=-ny}
 fun project(p:Pair<Float,Float>):Pair<Float,Float>{val d=(p.first-u.first)*nx+(p.second-u.second)*ny;return worldToLocal(l,(p.first+(gap-d)*nx) to (p.second+(gap-d)*ny))}
 return l.copy(shape=16,vertices=pts.mapIndexed{k,p->when(k){i->project(a);j->project(b);else->p}})
}
/** Keep all contours (including holes) from the Android path boolean operation. */
private fun contoursOf(path:Path):List<List<Pair<Float,Float>>> {
 val m=PathMeasure(path,true)
 val result=mutableListOf<List<Pair<Float,Float>>>()
 do {
   if(m.length>0.5f){
     val contour=Path()
     if(m.getSegment(0f,m.length,contour,true)){
       contour.close()
       val a=contour.approximate(.65f)
       val points=mutableListOf<Pair<Float,Float>>()
       for(i in a.indices step 3){
         val p=a[i+1] to a[i+2]
         if(points.lastOrNull()!=p)points.add(p)
       }
       if(points.size>1&&points.first()==points.last())points.removeAt(points.lastIndex)
       if(points.size>=3)result.add(points)
     }
   }
 }while(m.nextContour())
 return result
}
/** Rebase the layer to actual cut bounds while retaining the source-image transform. */
private fun reframe(a:StudioLayer,path:Path,id:String=a.id):StudioLayer?{
 val contours=contoursOf(path)
 if(contours.isEmpty())return null
 val bounds=RectF();path.computeBounds(bounds,true)
 val w=bounds.width();val h=bounds.height()
 if(w<1f||h<1f)return null
 val oldW=a.w*1440f;val oldH=a.h*3120f
 val center=localToWorld(a,(bounds.centerX()/oldW+.5f) to (bounds.centerY()/oldH+.5f))
 val normalized=contours.map{line->line.map{p->(p.first-bounds.left)/w to (p.second-bounds.top)/h}}
 val crop=studioPhotoRect(a)
 val photoBounds=listOf((crop.left-bounds.left)/w,(crop.top-bounds.top)/h,(crop.right-bounds.left)/w,(crop.bottom-bounds.top)/h)
 return a.copy(id=id,shape=16,cx=center.first/1440f,cy=center.second/3120f,w=w/1440f,h=h/3120f,
   vertices=normalized.first(),extraContours=normalized.drop(1),photoBounds=photoBounds,px=a.px*oldW/w,py=a.py*oldH/h)
}
fun splitStudioPanel(l:StudioLayer,direction:Int,gapPx:Float=20f):List<StudioLayer>{
 val w=l.w*1440f;val h=l.h*3120f
 val original=studioPath(l,w,h)
 val b=RectF();original.computeBounds(b,true)
 val nx=when(direction){0->1f;1->0f;else->.70710677f}
 val ny=when(direction){0->0f;1->1f;else->.70710677f}
 val extent=(hypot(b.width(),b.height())+gapPx+4f)*2f
 val centerX=b.centerX();val centerY=b.centerY()
 fun half(sign:Float):Path{
   val x=centerX+sign*nx*gapPx.coerceAtLeast(0f)/2f
   val y=centerY+sign*ny*gapPx.coerceAtLeast(0f)/2f
   val tx=-ny*extent;val ty=nx*extent
   val dx=sign*nx*extent;val dy=sign*ny*extent
   return Path().apply{moveTo(x+tx,y+ty);lineTo(x-tx,y-ty);lineTo(x-tx+dx,y-ty+dy);lineTo(x+tx+dx,y+ty+dy);close()}
 }
 return listOf(-1f,1f).mapNotNull{sign->
   val result=Path()
   if(result.op(original,half(sign),Path.Op.INTERSECT))reframe(l,result,UUID.randomUUID().toString())else null
 }
}
/** Merge as a true path union; keep disconnected contours instead of convexifying them. */
fun mergePanels(a:StudioLayer,b:StudioLayer,bridgeGap:Float=0f):StudioLayer?{
 val aw=a.w*1440f;val ah=a.h*3120f;val bw=b.w*1440f;val bh=b.h*3120f
 val first=studioPath(a,aw,ah)
 val second=studioPath(b,bw,bh)
 val center=worldToLocal(a,b.cx*1440f to b.cy*3120f)
 val tx=(center.first-.5f)*aw;val ty=(center.second-.5f)*ah
 val transform=Matrix().apply{setRotate(b.rotation-a.rotation);postTranslate(tx,ty)}
 second.transform(transform)
 val result=Path()
 if(!result.op(first,second,Path.Op.UNION))return null
 if(bridgeGap>0f){
 // Connect facing, nearly parallel edges only where their projected ranges overlap.
 // A union of the bridge and both cut paths preserves concave outer corners.
 data class Bridge(val distance:Float,val area:Float,val path:Path)
 fun edges(path:Path)=contoursOf(path).flatMap{p->p.indices.map{i->p[i] to p[(i+1)%p.size]}}
 var best:Bridge?=null
 val firstEdges=edges(first);val secondEdges=edges(second)
 for((u,v) in firstEdges)for((q,s) in secondEdges){
 val dx=v.first-u.first;val dy=v.second-u.second;val length=hypot(dx,dy)
 val ex=s.first-q.first;val ey=s.second-q.second;val el=hypot(ex,ey)
 if(length<4f||el<4f)continue
 val tx=dx/length;val ty=dy/length;val nx=-ty;val ny=tx
 if(abs(tx*ex/el+ty*ey/el)<.98f)continue
 fun proj(p:Pair<Float,Float>)=(p.first-u.first)*tx+(p.second-u.second)*ty
 fun normal(p:Pair<Float,Float>)=(p.first-u.first)*nx+(p.second-u.second)*ny
 val nq=normal(q);val ns=normal(s)
 if(nq*ns<=0f||max(abs(nq),abs(ns))>bridgeGap+2f||abs(nq-ns)>10f)continue
 val start=max(0f,min(proj(q),proj(s)));val end=min(length,max(proj(q),proj(s)))
 if(end-start<4f)continue
 val d1=nq+(ns-nq)*(start-proj(q))/(proj(s)-proj(q))
 val d2=nq+(ns-nq)*(end-proj(q))/(proj(s)-proj(q))
 val distance=(abs(d1)+abs(d2))/2
 val sign=if(d1>0)1f else -1f
 val bridge=Path().apply{
 moveTo(u.first+start*tx-nx*sign,u.second+start*ty-ny*sign)
 lineTo(u.first+end*tx-nx*sign,u.second+end*ty-ny*sign)
 lineTo(u.first+end*tx+nx*(d2+sign),u.second+end*ty+ny*(d2+sign))
 lineTo(u.first+start*tx+nx*(d1+sign),u.second+start*ty+ny*(d1+sign));close()
 }
 val previous=best
 val area=end-start
 if(previous==null||distance<previous.distance-1f||(abs(distance-previous.distance)<=1f&&area>previous.area))best=Bridge(distance,area,bridge)
 }
 best?.let{result.op(it.path,Path.Op.UNION)}
 }
 return reframe(a,result)
}
