package raytracer.util

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

object ImageWriter {
  def savePNG(buffer: java.nio.ByteBuffer, width: Int, height: Int, filename: String): Unit = {
    val image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val floatBuffer = buffer.asFloatBuffer()

    for (y <- 0 until height) {
      for (x <- 0 until width) {
        val offset = (y * width + x) * 4 // 4 floats per pixel (vec4)
        val r = Math.max(0, Math.min(255, (floatBuffer.get(offset) * 255).toInt))
        val g = Math.max(0, Math.min(255, (floatBuffer.get(offset + 1) * 255).toInt))
        val b = Math.max(0, Math.min(255, (floatBuffer.get(offset + 2) * 255).toInt))

        val rgb = (r << 16) | (g << 8) | b
        image.setRGB(x, height - 1 - y, rgb) // Flip Y
      }
    }

    val file = new File(filename)
    ImageIO.write(image, "png", file)
    println(s"Image saved to ${file.getAbsolutePath}")
  }
}
