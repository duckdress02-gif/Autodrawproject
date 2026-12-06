package com.example.autodraw

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle

class PickerActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, 1)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data
        if (res == RESULT_OK && uri != null) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                contentResolver.openInputStream(uri)?.use { DrawService.bitmap = BitmapFactory.decodeStream(it, null, opts) }
                DrawService.instance?.onImagePicked()
            } catch (_: Exception) {}
        }
        finish()
    }
}
