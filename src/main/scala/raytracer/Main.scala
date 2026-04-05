package raytracer

import raytracer.vulkan.{VulkanContext, ComputePipeline, VulkanBuffer}
import raytracer.core.{GPUSphere, GPUSceneData}
import raytracer.util.ImageWriter
import org.lwjgl.vulkan.*
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VK10.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer

object Main {
  def main(args: Array[String]): Unit = {
    println("Starting Scala Vulkan Raytracer...")

    val width = 800
    val height = 600

    val vkContext = new VulkanContext()

    try {
      vkContext.init()

      val computePipeline = new ComputePipeline(vkContext)
      computePipeline.init()

      // 1. Setup Output Buffer (Image) - vec4 per pixel = 16 bytes
      val outputBuffer = new VulkanBuffer(vkContext)
      val imageSize = (width * height * 16).toLong
      outputBuffer.create(imageSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT)

      // 2. Setup Scene Buffer
      val spheres = Array(
        GPUSphere(0f, 0f, -1f, 0.5f, 1f, 0f, 0f), // Red sphere
        GPUSphere(0f, -100.5f, -1f, 100f, 0.7f, 0.7f, 0.7f) // Grey floor
      )
      val flatSceneData = spheres.flatMap(_.toFloatArray)
      // Header: numSpheres + 3 padding ints (16 bytes), then sphere data
      val sceneBufferSize = (16 + flatSceneData.length * 4).toLong

      val sceneBuffer = new VulkanBuffer(vkContext)
      sceneBuffer.create(sceneBufferSize, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT)

      // Copy scene data to GPU
      val sceneMapped = sceneBuffer.map()
      sceneMapped.putInt(spheres.length) // numSpheres
      sceneMapped.putInt(0) // pad1
      sceneMapped.putInt(0) // pad2
      sceneMapped.putInt(0) // pad3
      flatSceneData.foreach(f => sceneMapped.putFloat(f))
      sceneBuffer.unmap()

      // 3. Bind buffers to pipeline
      computePipeline.updateDescriptorSets(outputBuffer.buffer, sceneBuffer.buffer)

      println("Buffers created and bound. Dispatching compute shader...")

      // 4. Dispatch
      dispatchCompute(vkContext, computePipeline, width, height)

      // 5. Retrieve and Save Image
      val imageMapped = outputBuffer.map()
      ImageWriter.savePNG(imageMapped, width, height, "output.png")
      outputBuffer.unmap()
      println("Render complete! Saved to output.png")

      // Cleanup
      outputBuffer.destroy()
      sceneBuffer.destroy()
      computePipeline.destroy()

    } catch {
      case e: Exception =>
        e.printStackTrace()
        System.exit(1)
    } finally {
      vkContext.cleanup()
      println("Vulkan resources cleaned up.")
    }
  }

  def dispatchCompute(ctx: VulkanContext, pipeline: ComputePipeline, width: Int, height: Int): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      // Create Command Pool
      val poolInfo = VkCommandPoolCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
        .queueFamilyIndex(0)
        .flags(VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT)

      val pPool = stack.mallocLong(1)
      vkCreateCommandPool(ctx.device, poolInfo, null, pPool)
      val commandPool = pPool.get(0)

      // Allocate Command Buffer
      val allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
        .commandPool(commandPool)
        .level(VK_COMMAND_BUFFER_LEVEL_PRIMARY)
        .commandBufferCount(1)

      val pCmdBuf = stack.mallocPointer(1)
      vkAllocateCommandBuffers(ctx.device, allocInfo, pCmdBuf)
      val cmdBuf = new VkCommandBuffer(pCmdBuf.get(0), ctx.device)

      // Begin Recording
      val beginInfo = VkCommandBufferBeginInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)
        .flags(VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT)

      vkBeginCommandBuffer(cmdBuf, beginInfo)

      // Bind Pipeline and Descriptor Set
      vkCmdBindPipeline(cmdBuf, VK_PIPELINE_BIND_POINT_COMPUTE, pipeline.pipeline)
      vkCmdBindDescriptorSets(cmdBuf, VK_PIPELINE_BIND_POINT_COMPUTE, pipeline.pipelineLayout, 0, stack.longs(pipeline.descriptorSet), null)

      // Dispatch: 800x600 image / 16x16 local size = 50x38 groups
      vkCmdDispatch(cmdBuf, (width + 15) / 16, (height + 15) / 16, 1)

      vkEndCommandBuffer(cmdBuf)

      // Submit
      val submitInfo = VkSubmitInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_SUBMIT_INFO)
        .pCommandBuffers(stack.pointers(cmdBuf))

      vkQueueSubmit(ctx.computeQueue, submitInfo, 0L)
      vkQueueWaitIdle(ctx.computeQueue)

      // Cleanup temporary command resources
      vkDestroyCommandPool(ctx.device, commandPool, null)
    } finally {
      stack.pop()
    }
  }
}
