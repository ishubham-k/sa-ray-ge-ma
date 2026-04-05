package raytracer.core

case class GPUSphere(
  centerX: Float, centerY: Float, centerZ: Float,
  radius: Float,
  colorR: Float, colorG: Float, colorB: Float
) {
  // Must match GLSL struct: vec3 center, float radius, vec3 color, float _pad = 8 floats
  def toFloatArray: Array[Float] = Array(centerX, centerY, centerZ, radius, colorR, colorG, colorB, 0f)
}

case class GPUSceneData(
  spheres: Array[GPUSphere],
  numSpheres: Int
)