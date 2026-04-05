package raytracer.vulkan

import org.lwjgl.vulkan.*
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VK10.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer

class VulkanBuffer(val context: VulkanContext) {
  var buffer: Long = 0L
  var memory: Long = 0L
  var size: Long = 0L

  def create(size: Long, usage: Int, properties: Int): Unit = {
    this.size = size
    val stack = MemoryStack.stackPush()
    try {
      val bufferInfo = VkBufferCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO)
        .size(size)
        .usage(usage)
        .sharingMode(VK_SHARING_MODE_EXCLUSIVE)

      val pBuffer = stack.mallocLong(1)
      if (vkCreateBuffer(context.device, bufferInfo, null, pBuffer) != VK_SUCCESS) {
        throw new RuntimeException("Failed to create Vulkan buffer")
      }
      buffer = pBuffer.get(0)

      val memRequirements = VkMemoryRequirements.calloc(stack)
      vkGetBufferMemoryRequirements(context.device, buffer, memRequirements)

      val allocInfo = VkMemoryAllocateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
        .allocationSize(memRequirements.size())
        .memoryTypeIndex(findMemoryType(memRequirements.memoryTypeBits(), properties))

      val pMemory = stack.mallocLong(1)
      if (vkAllocateMemory(context.device, allocInfo, null, pMemory) != VK_SUCCESS) {
        throw new RuntimeException("Failed to allocate Vulkan memory")
      }
      memory = pMemory.get(0)

      vkBindBufferMemory(context.device, buffer, memory, 0)
    } finally {
      stack.pop()
    }
  }

  private def findMemoryType(typeFilter: Int, properties: Int): Int = {
    val stack = MemoryStack.stackPush()
    try {
      val memProperties = VkPhysicalDeviceMemoryProperties.malloc(stack)
      vkGetPhysicalDeviceMemoryProperties(context.physicalDevice, memProperties)

      val result = (0 until memProperties.memoryTypeCount()).find { i =>
        (typeFilter & (1 << i)) != 0 &&
          (memProperties.memoryTypes().get(i).propertyFlags() & properties) == properties
      }
      result.getOrElse(throw new RuntimeException("Failed to find suitable memory type"))
    } finally {
      stack.pop()
    }
  }

  def map(): ByteBuffer = {
    val stack = MemoryStack.stackPush()
    try {
      val pData = stack.mallocPointer(1)
      vkMapMemory(context.device, memory, 0, size, 0, pData)
      MemoryUtil.memByteBuffer(pData.get(0), size.toInt)
    } finally {
      stack.pop()
    }
  }

  def unmap(): Unit = {
    vkUnmapMemory(context.device, memory)
  }

  def destroy(): Unit = {
    if (buffer != 0L) vkDestroyBuffer(context.device, buffer, null)
    if (memory != 0L) vkFreeMemory(context.device, memory, null)
  }
}
