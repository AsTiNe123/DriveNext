package com.example.drivenext.ui.cars

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AttributeSet
import android.util.LruCache
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.drivenext.DriveNextApp
import com.example.drivenext.R
import com.example.drivenext.domain.AppException
import com.example.drivenext.domain.model.Car
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CarPhotoView(context: Context, attrs: AttributeSet? = null) : AppCompatImageView(context, attrs) {
    private var path: String? = null
    private var request: Job? = null

    fun show(car: Car, photoPath: String? = car.photoPaths.firstOrNull()) {
        request?.cancel()
        path = photoPath
        scaleType = ScaleType.FIT_CENTER
        if (photoPath == null) {
            val crossover = car.brand.equals("Tesla", ignoreCase = true) ||
                car.model.substringBefore(' ').uppercase() in setOf("X5", "Q7", "RAV4")
            setImageResource(if (crossover) R.drawable.sample_crossover else R.drawable.sample_sedan)
        } else {
            setImageResource(R.drawable.ic_car_body)
            if (isAttachedToWindow) loadPhoto()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        loadPhoto()
    }

    override fun onDetachedFromWindow() {
        request?.cancel()
        super.onDetachedFromWindow()
    }

    private fun loadPhoto() {
        val key = path ?: return
        cache.get(key)?.let { setImageBitmap(it); return }
        val repository = (context.applicationContext as DriveNextApp).container.carRepository
        request = findViewTreeLifecycleOwner()?.lifecycleScope?.launch {
            val bitmap = try {
                withContext(Dispatchers.IO) {
                    val bytes = repository.downloadPhoto(key)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            } catch (e: AppException) {
                return@launch
            }
            if (bitmap != null && path == key) {
                cache.put(key, bitmap)
                setImageBitmap(bitmap)
            }
        }
    }

    private companion object {
        val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap) = value.byteCount
        }
    }
}
