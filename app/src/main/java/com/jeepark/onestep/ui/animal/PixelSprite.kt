package com.jeepark.onestep.ui.animal

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter

/** 픽셀 그림 한 장. 크기의 단위는 그림의 픽셀 한 칸이다. */
class PixelSprite(private val bitmap: Bitmap) {
    val width: Int = bitmap.width
    val height: Int = bitmap.height

    /** 그림이 있는 마지막 줄까지의 높이. 아래쪽 투명한 줄을 빼고 발을 땅에 맞출 때 쓴다. */
    val footRow: Int = bitmap.lastDrawnRow() + 1

    val image: ImageBitmap by lazy { bitmap.asImageBitmap() }
}

private fun Bitmap.lastDrawnRow(): Int {
    val argb = IntArray(width * height)
    getPixels(argb, 0, width, 0, 0, width, height)
    return argb.indexOfLast { it ushr ALPHA_SHIFT != 0 } / width
}

private const val ALPHA_SHIFT = 24

/** `src/main/resources/animals/<id>.png`를 읽는다. */
internal fun loadAnimalSprite(id: String): PixelSprite = loadSprite("animals/$id.png")

/** `src/main/resources/`의 [file]을 읽는다. */
internal fun loadSprite(file: String): PixelSprite {
    val bytes = checkNotNull(PixelSprite::class.java.getResourceAsStream("/$file")) { "$file 그림이 없습니다" }
        .use { it.readBytes() }
    return PixelSprite(checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) { "$file 은 읽을 수 없는 그림입니다" })
}

/** 동물 그림을 비율을 유지하며 가운데에 그린다. 픽셀이 뭉개지지 않게 늘린다. */
@Composable
fun AnimalImage(animal: Animal, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) =
    SpriteImage(animal.sprite, modifier, colorFilter)

/** 픽셀 그림을 비율을 유지하며 가운데에 그린다. */
@Composable
fun SpriteImage(sprite: PixelSprite, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    val painter = remember(sprite) { BitmapPainter(sprite.image, filterQuality = FilterQuality.None) }
    Image(painter = painter, contentDescription = null, modifier = modifier, colorFilter = colorFilter)
}
