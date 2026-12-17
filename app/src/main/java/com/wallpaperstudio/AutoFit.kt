package com.wallpaperstudio

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import kotlin.math.*

/** Normalized focus box. Keep the whole scene when no distinct subject stands out. */
internal fun sceneFocus(image: Bitmap): RectF {
    val size = 96
    val small = Bitmap.createScaledBitmap(image, size, size, true)
    val pixels = IntArray(size * size)
    small.getPixels(pixels, 0, size, 0, 0, size, size)
    if (small !== image) small.recycle()
    fun difference(a: Int, b: Int) = abs(Color.red(a)-Color.red(b)) +
        abs(Color.green(a)-Color.green(b)) + abs(Color.blue(a)-Color.blue(b)) +
        abs(Color.alpha(a)-Color.alpha(b))
    val xs = FloatArray(size)
    val ys = FloatArray(size)
    for (y in 1 until size-1) for (x in 1 until size-1) {
        val i = y*size+x
        val edges = difference(pixels[i-1], pixels[i+1]) + difference(pixels[i-size], pixels[i+size])
        val weight = (edges-48).coerceIn(0, 500).toFloat()
        xs[x] += weight
        ys[y] += weight
    }
    val total = xs.sum()
    if (total < 2500f) return RectF(0f,0f,1f,1f)
    fun quantile(weights: FloatArray, fraction: Float): Float {
        var remaining = total*fraction
        for (i in weights.indices) {
            remaining -= weights[i]
            if (remaining <= 0) return (i+.5f)/size
        }
        return 1f
    }
    return RectF(quantile(xs,.06f), quantile(ys,.06f), quantile(xs,.94f), quantile(ys,.94f))
}

internal fun autoFit(layer: StudioLayer, bitmap: Bitmap): StudioLayer {
    val faces = try {
        FaceDetection.getClient(com.google.mlkit.vision.face.FaceDetectorOptions.Builder().build()).use { detector ->
            Tasks.await(detector.process(InputImage.fromBitmap(bitmap, 0)))
        }
    } catch (_: Exception) { emptyList() }
    val focus = if (faces.isEmpty()) sceneFocus(bitmap) else {
        val bounds = RectF()
        for (face in faces) bounds.union(RectF(face.boundingBox))
        RectF(bounds.left/bitmap.width, bounds.top/bitmap.height,
            bounds.right/bitmap.width, bounds.bottom/bitmap.height)
    }
    return fitFocus(layer, bitmap.width, bitmap.height, focus, faces.isNotEmpty())
}

internal fun fitFocus(l: StudioLayer, width: Int, height: Int, box: RectF, face: Boolean): StudioLayer {
    val frame = studioPhotoRect(l)
    val w = frame.width()
    val h = frame.height()
    require(w > 0 && h > 0)
    val cover = max(w/width,h/height)
    val margin = if (face) .56f else .86f
    val scale = min(w/(width*box.width().coerceAtLeast(.05f)), h/(height*box.height().coerceAtLeast(.05f))) * margin
    val zoom = (scale/cover).coerceIn(1f, if (face) 1.85f else 1.35f)
    val dw = width*cover*zoom
    val dh = height*cover*zoom
    fun shift(delta: Float, excess: Float): Float {
        val limit = max(0f, excess/2)
        return delta.coerceIn(-limit,limit)
    }
    val x = shift((.5f-box.centerX())*dw, dw-w) * (if (l.mirrorPhoto) -1f else 1f)
    val y = shift((.5f-box.centerY())*dh - (if (face) .1f*h else 0f), dh-h)
    return l.copy(px=(x/(1440f*l.w)).coerceIn(-2f,2f), py=(y/(3120f*l.h)).coerceIn(-2f,2f),
        zoom=zoom, photoRotation=0f)
}
