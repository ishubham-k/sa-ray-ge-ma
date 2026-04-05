package raytracer.core

case class Vec3(x: Float, y: Float, z: Float) {
  def +(other: Vec3): Vec3 = Vec3(x + other.x, y + other.y, z + other.z)
  def -(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
  def *(scalar: Float): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)
  def *(other: Vec3): Vec3 = Vec3(x * other.x, y * other.y, z * other.z)
  
  def dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z
  
  def cross(other: Vec3): Vec3 = Vec3(
    y * other.z - z * other.y,
    z * other.x - x * other.z,
    x * other.y - y * other.x
  )
  
  def length: Float = Math.sqrt(x * x + y * y + z * z).toFloat
  
  def normalize: Vec3 = {
    val len = length
    if (len == 0) this else this * (1.0f / len)
  }
}

object Vec3 {
  val Zero = Vec3(0f, 0f, 0f)
  val One = Vec3(1f, 1f, 1f)
}

case class Ray(origin: Vec3, direction: Vec3) {
  def pointAt(t: Float): Vec3 = origin + direction * t
}

trait Hittable {
  def hit(ray: Ray, tMin: Float, tMax: Float): Option[HitRecord]
}

case class HitRecord(t: Float, p: Vec3, normal: Vec3, frontFace: Boolean)