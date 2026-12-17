package com.wallpaperstudio

import android.graphics.PathMeasure
import kotlin.math.*

/** Geometry is stored in normalized layer coordinates; rotation uses physical pixels. */
fun layerPolygon(layer:StudioLayer):List<Pair<Float,Float>> {
 if(layer.shape==16&&layer.vertices.size>=3)return layer.vertices
 if(layer.shape==0||layer.shape==1||layer.shape==13||layer.shape==14)return listOf(0f to 0f,1f to 0f,1f to 1f,0f to 1f)
 val w=layer.w*1440f;val h=layer.h*3120f
 val measure=PathMeasure(studioPath(layer,w,h),true)
 val n=64
 val pos=FloatArray(2)
 return (0 until n).map { i->measure.getPosTan(measure.length*i/n,pos,null);(pos[0]/w+.5f) to (pos[1]/h+.5f) }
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
fun mergePanels(a:StudioLayer,b:StudioLayer):StudioLayer{
 // Convex enclosure intentionally removes the gap between two adjacent panels.
 val all=(layerPolygon(a).map{localToWorld(a,it)}+layerPolygon(b).map{localToWorld(b,it)}).distinct().sortedWith(compareBy<Pair<Float,Float>>{it.first}.thenBy{it.second})
 fun cross(o:Pair<Float,Float>,p:Pair<Float,Float>,q:Pair<Float,Float>)=(p.first-o.first)*(q.second-o.second)-(p.second-o.second)*(q.first-o.first)
 fun half(points:List<Pair<Float,Float>>):List<Pair<Float,Float>>{val result=mutableListOf<Pair<Float,Float>>();for(p in points){while(result.size>=2&&cross(result[result.size-2],result.last(),p)<=0)result.removeAt(result.lastIndex);result.add(p)};return result}
 val hull=half(all).dropLast(1)+half(all.asReversed()).dropLast(1)
 if(hull.size<3)return a
 val panel=panelFromPoints(hull.map{it.first/1440f to it.second/3120f})
 return a.copy(shape=16,vertices=panel.vertices,cx=panel.cx,cy=panel.cy,w=panel.w,h=panel.h,rotation=0f)
}
