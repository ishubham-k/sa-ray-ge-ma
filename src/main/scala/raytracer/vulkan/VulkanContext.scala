package raytracer.vulkan

import org.lwjgl.vulkan.*
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VK10.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.IntBuffer

class VulkanContext {
  var instance: VkInstance = _
  var physicalDevice: VkPhysicalDevice = _
  var device: VkDevice = _
  var computeQueue: VkQueue = _

  def init(): Unit = {
    println("Initializing Vulkan...")
    createInstance()
    pickPhysicalDevice()
    createLogicalDevice()
    println("Vulkan initialized successfully.")
  }

  private def createInstance(): Unit = {
    var instanceHandle: Long = 0L
    val stack = MemoryStack.stackPush()
    try {
      val appInfo = VkApplicationInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_APPLICATION_INFO)
        .pApplicationName(stack.UTF8("Scala Raytracer"))
        .applicationVersion(VK_API_VERSION_1_0)
        .pEngineName(stack.UTF8("No Engine"))
        .engineVersion(VK_API_VERSION_1_0)
        .apiVersion(VK_API_VERSION_1_0)

      val createInfo = VkInstanceCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
        .pApplicationInfo(appInfo)

      val pInstance = stack.mallocPointer(1)
      if (vkCreateInstance(createInfo, null, pInstance) != VK_SUCCESS) {
        throw new RuntimeException("Failed to create Vulkan instance")
      }
      instanceHandle = pInstance.get(0)
    } finally {
      stack.pop()
    }
    // Create VkInstance outside of stack scope — its constructor queries extensions using the stack
    instance = new VkInstance(instanceHandle, VkInstanceCreateInfo.calloc().sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO))
  }

  private def pickPhysicalDevice(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val pDeviceCount = stack.mallocInt(1)
      vkEnumeratePhysicalDevices(instance, pDeviceCount, null)

      if (pDeviceCount.get(0) == 0) {
        throw new RuntimeException("Failed to find GPUs with Vulkan support")
      }

      val pPhysicalDevices = stack.mallocPointer(pDeviceCount.get(0))
      vkEnumeratePhysicalDevices(instance, pDeviceCount, pPhysicalDevices)

      // Simplified: Pick the first one
      physicalDevice = new VkPhysicalDevice(pPhysicalDevices.get(0), instance)
    } finally {
      stack.pop()
    }
  }

  private def createLogicalDevice(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val queueCreateInfo = VkDeviceQueueCreateInfo.calloc(1, stack)
      queueCreateInfo.get(0)
        .sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO)
        .queueFamilyIndex(0) // Assuming 0 is compute/graphics
        .pQueuePriorities(stack.floats(1.0f))

      val deviceCreateInfo = VkDeviceCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
        .pQueueCreateInfos(queueCreateInfo)

      val pDevice = stack.mallocPointer(1)
      if (vkCreateDevice(physicalDevice, deviceCreateInfo, null, pDevice) != VK_SUCCESS) {
        throw new RuntimeException("Failed to create logical device")
      }
      device = new VkDevice(pDevice.get(0), physicalDevice, deviceCreateInfo)

      val pQueue = stack.mallocPointer(1)
      vkGetDeviceQueue(device, 0, 0, pQueue)
      computeQueue = new VkQueue(pQueue.get(0), device)
    } finally {
      stack.pop()
    }
  }

  def cleanup(): Unit = {
    if (device != null) vkDestroyDevice(device, null)
    if (instance != null) vkDestroyInstance(instance, null)
  }
}
