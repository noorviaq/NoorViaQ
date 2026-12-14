/*
 * NoorViaQ body-part check
 * Copyright (C) 2026 NoorViaQ
 *
 * This file runs the NudeNet detector (https://github.com/notAI-tech/NudeNet), which is licensed
 * under the GNU Affero General Public License v3.0. This file is therefore published under the
 * same license: you can redistribute it and/or modify it under the terms of the GNU Affero
 * General Public License as published by the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Affero General Public License for more details: https://www.gnu.org/licenses/agpl-3.0.html
 *
 * Public copy: https://github.com/noorviaq/NoorViaQ/tree/main/content-check
 */
package com.noorviaq.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Looks for uncovered body parts in a picture, on the phone.
 *
 * Model: NudeNet 320n (YOLOv8n), converted to TensorFlow Lite with a fixed 640x640 input
 * (https://huggingface.co/enaser/blurguard-models, nudenet_320n_640_fp16.tflite). It is downloaded
 * with the upload check pack, next to the open_nsfw model.
 * Input: [1, 640, 640, 3] RGB from 0 to 1, the picture fitted inside the square on grey (114).
 * Output: [1, 22, 8400]: per anchor four box values, then one score (0..1) for each of 18 parts.
 * Only the highest score of each part is used, so no boxes are needed.
 */
object OnDeviceParts {
    const val MODEL_FILE = "nudenet.tflite"
    private const val FOLDER = "upload_check"
    private const val SIZE = 640
    private const val ANCHORS = 8400

    /** The model's parts, in its output order. */
    val LABELS = listOf(
        "FEMALE_GENITALIA_COVERED", "FACE_FEMALE", "BUTTOCKS_EXPOSED", "FEMALE_BREAST_EXPOSED",
        "FEMALE_GENITALIA_EXPOSED", "MALE_BREAST_EXPOSED", "ANUS_EXPOSED", "FEET_EXPOSED",
        "BELLY_COVERED", "FEET_COVERED", "ARMPITS_COVERED", "ARMPITS_EXPOSED",
        "FACE_MALE", "BELLY_EXPOSED", "MALE_GENITALIA_EXPOSED", "ANUS_COVERED",
        "FEMALE_BREAST_COVERED", "BUTTOCKS_COVERED"
    )

    /** Refused for anyone, even when small: private parts. */
    private val ALWAYS = mapOf(
        "FEMALE_GENITALIA_EXPOSED" to 0.25f,
        "MALE_GENITALIA_EXPOSED" to 0.25f,
        "ANUS_EXPOSED" to 0.25f,
        "FEMALE_BREAST_EXPOSED" to 0.3f,
        "BUTTOCKS_EXPOSED" to 0.35f
    )

    /** Signs that a woman is in the picture. */
    private val WOMAN = mapOf(
        "FACE_FEMALE" to 0.4f,
        "FEMALE_BREAST_COVERED" to 0.4f,
        "FEMALE_GENITALIA_COVERED" to 0.4f
    )

    /** Refused too when a woman is in the picture: her body has to be covered. */
    private val WOMAN_UNCOVERED = mapOf(
        "BELLY_EXPOSED" to 0.4f,
        "ARMPITS_EXPOSED" to 0.4f,
        "MALE_BREAST_EXPOSED" to 0.4f
    )

    @Volatile
    private var interpreter: Interpreter? = null

    fun modelFile(ctx: Context) = File(File(ctx.applicationContext.filesDir, FOLDER), MODEL_FILE)

    /**
     * True when [scores] (the highest score of each part, by name) should keep a picture from
     * being uploaded.
     */
    fun refuses(scores: Map<String, Float>): Boolean {
        fun over(limits: Map<String, Float>) = limits.any { (part, limit) -> (scores[part] ?: 0f) >= limit }
        return over(ALWAYS) || (over(WOMAN) && over(WOMAN_UNCOVERED))
    }

    /** Call off the main thread. */
    fun refuses(ctx: Context, bitmap: Bitmap): Boolean = refuses(scores(ctx, bitmap))

    /** The highest score of each part in [bitmap]. Call off the main thread. */
    fun scores(ctx: Context, bitmap: Bitmap): Map<String, Float> {
        val input = letterbox(bitmap)
        val output = Array(1) { Array(4 + LABELS.size) { FloatArray(ANCHORS) } }
        synchronized(this) { interpreterFor(ctx).run(input, output) }
        val rows = output[0]
        return LABELS.mapIndexed { i, label -> label to (rows[4 + i].maxOrNull() ?: 0f) }.toMap()
    }

    private fun interpreterFor(ctx: Context): Interpreter {
        interpreter?.let { return it }
        synchronized(this) {
            interpreter?.let { return it }
            val model = FileInputStream(modelFile(ctx)).channel.use { it.map(FileChannel.MapMode.READ_ONLY, 0, it.size()) }
            return Interpreter(model, Interpreter.Options().setNumThreads(4)).also { interpreter = it }
        }
    }

    /** The picture fitted inside a 640x640 grey square without stretching it, as the model was trained. */
    private fun letterbox(bitmap: Bitmap): ByteBuffer {
        val k = minOf(SIZE.toFloat() / bitmap.width, SIZE.toFloat() / bitmap.height)
        val w = (bitmap.width * k).toInt().coerceIn(1, SIZE)
        val h = (bitmap.height * k).toInt().coerceIn(1, SIZE)
        val square = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        try {
            Canvas(square).apply {
                drawColor(Color.rgb(114, 114, 114))
                val left = (SIZE - w) / 2
                val top = (SIZE - h) / 2
                drawBitmap(bitmap, null, Rect(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            val pixels = IntArray(SIZE * SIZE)
            square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
            val buffer = ByteBuffer.allocateDirect(SIZE * SIZE * 3 * 4).order(ByteOrder.nativeOrder())
            for (p in pixels) {
                buffer.putFloat(((p shr 16) and 0xFF) / 255f)
                buffer.putFloat(((p shr 8) and 0xFF) / 255f)
                buffer.putFloat((p and 0xFF) / 255f)
            }
            buffer.rewind()
            return buffer
        } finally {
            square.recycle()
        }
    }
}
