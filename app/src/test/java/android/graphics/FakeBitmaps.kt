package android.graphics

import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

// 단위 테스트(JVM)에는 안드로이드의 그림 기능이 없어, 같은 이름의 가짜로 PNG를 읽는다.
// 앱이 쓰는 기능만 흉내 낸다.

class Bitmap(private val image: BufferedImage) {
    fun getWidth(): Int = image.width
    fun getHeight(): Int = image.height

    @Suppress("LongParameterList")
    fun getPixels(pixels: IntArray, offset: Int, stride: Int, x: Int, y: Int, width: Int, height: Int) {
        image.getRGB(x, y, width, height, pixels, offset, stride)
    }
}

object BitmapFactory {
    @JvmStatic
    fun decodeByteArray(data: ByteArray, offset: Int, length: Int): Bitmap? =
        ImageIO.read(ByteArrayInputStream(data, offset, length))?.let(::Bitmap)
}
