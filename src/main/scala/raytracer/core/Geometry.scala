package raytracer.core

import scala.util.Random

case class Sphere(center: Vec3, radius: Float) extends Hittable {
  override def hit(ray: Ray, tMin: Float, tMax: Float): Option[HitRecord] = {
    val oc = ray.origin - center
    val a = ray.direction.dot(ray.direction)
    val b = 2.0f * oc.dot(ray.direction)
    val c = oc.dot(oc) - radius * radius
    val discriminant = b * b - 4 * a * c

    if (discriminant < 0) {
      None
    } else {
      val root = Math.sqrt(discriminant).toFloat
      val temp = (-b - root) / (2.0f * a)
      
      if (temp < tMax && temp > tMin) {
        val p = ray.pointAt(temp)
        val normal = (p - center) * (1.0f / radius)
        Some(HitRecord(temp, p, normal, ray.direction.dot(normal) < 0))
      } else {
        val temp2 = (-b + root) / (2.0f * a)
        if (temp2 < tMax && temp2 > tMin) {
          val p = ray.pointAt(temp2)
          val normal = (p - center) * (1.0f / radius)
          Some(HitRecord(temp2, p, normal, ray.direction.dot(normal) < 0))
        } else {
          None
        }
      }
    }
  }
}

case class Plane(point: Vec3, normal: Vec3) extends Hittable {
  override def hit(ray: Ray, tMin: Float, tMax: Float): Option[HitRecord] = {
    val denom = normal.dot(ray.direction)
    if (Math.abs(denom).toFloat > 1e-6f) {
      val t = (point - ray.origin).dot(normal) / denom
      if (t < tMax && t > tMin) {
        val p = ray.pointAt(t)
        Some(HitRecord(t, p, normal, denom < 0))
      } else None
    } else None
  }
}

class Scene {
  private val objects = new java.util.ArrayList[Hittable]()

  def add(obj: Hittable): Unit = objects.add(obj)

  def hit(ray: Ray, tMin: Float, tMax: Float): Option[HitRecord] = {
    var closestSoFar = tMax
    var hitRecord: Option[HitRecord] = None

    var i = 0
    while (i < objects.size()) {
      val obj = objects.get(i)
      obj.hit(ray, tMin, closestSoFar).foreach { record =>
        closestSoFar = record.t
        hitRecord = Some(record)
      }
      i += 1
    }
    hitRecord
  }
}