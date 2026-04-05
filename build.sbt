scalaVersion := "3.3.1"

val lwjglVersion = "3.3.1"
val lwjglNatives = "natives-linux"

fork := true
javaOptions += "-Xss4m"
javaOptions += "-Dorg.lwjgl.system.stackSize=1024"

libraryDependencies ++= Seq(
  "org.lwjgl" % "lwjgl" % lwjglVersion,
  "org.lwjgl" % "lwjgl-vulkan" % lwjglVersion,
  "org.lwjgl" % "lwjgl-stb" % lwjglVersion,

  // Natives
  "org.lwjgl" % "lwjgl" % lwjglVersion classifier lwjglNatives,
  "org.lwjgl" % "lwjgl-stb" % lwjglVersion classifier lwjglNatives
)
