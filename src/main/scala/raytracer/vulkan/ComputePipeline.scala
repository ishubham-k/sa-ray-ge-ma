package raytracer.vulkan

import org.lwjgl.vulkan.*
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VK10.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.{ByteBuffer, FloatBuffer}
import java.nio.file.{Files, Paths}
import scala.io.Source

class ComputePipeline(ctx: VulkanContext) {
  var pipeline: Long = 0L
  var pipelineLayout: Long = 0L
  var descriptorSetLayout: Long = 0L
  var descriptorSet: Long = 0L
  var descriptorPool: Long = 0L

  def init(): Unit = {
    createDescriptorSetLayout()
    createPipeline()
    createDescriptorPool()
    createDescriptorSets()
  }

  private def createDescriptorSetLayout(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val bindings = VkDescriptorSetLayoutBinding.calloc(2, stack)
      bindings.get(0)
        .binding(0)
        .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
        .descriptorCount(1)
        .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT)
      bindings.get(1)
        .binding(1)
        .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
        .descriptorCount(1)
        .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT)

      val layoutInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO)
        .pBindings(bindings)

      val pLayout = stack.mallocLong(1)
      vkCreateDescriptorSetLayout(ctx.device, layoutInfo, null, pLayout)
      descriptorSetLayout = pLayout.get(0)
    } finally {
      stack.pop()
    }
  }

  private def createPipeline(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val shaderBytes = Files.readAllBytes(Paths.get("src/main/resources/shaders/raytrace.spv"))
      val pShaderCode = MemoryUtil.memAlloc(shaderBytes.length)
      pShaderCode.put(shaderBytes)
      pShaderCode.flip()

      val shaderModuleCreateInfo = VkShaderModuleCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO)
        .pCode(pShaderCode)

      val pShaderModule = stack.mallocLong(1)
      vkCreateShaderModule(ctx.device, shaderModuleCreateInfo, null, pShaderModule)
      val shaderModule = pShaderModule.get(0)

      val pStage = VkPipelineShaderStageCreateInfo.calloc(1, stack)
      pStage.get(0)
        .sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
        .stage(VK_SHADER_STAGE_COMPUTE_BIT)
        .module(shaderModule)
        .pName(stack.UTF8("main"))

      val layoutInfo = VkPipelineLayoutCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO)
        .pSetLayouts(stack.longs(descriptorSetLayout))

      val pLayout = stack.mallocLong(1)
      vkCreatePipelineLayout(ctx.device, layoutInfo, null, pLayout)
      pipelineLayout = pLayout.get(0)

      val pipelineInfo = VkComputePipelineCreateInfo.calloc(1, stack)
      pipelineInfo.get(0)
        .sType(VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO)
        .stage(pStage.get(0))
        .layout(pipelineLayout)

      val pPipeline = stack.mallocLong(1)
      vkCreateComputePipelines(ctx.device, 0L, pipelineInfo, null, pPipeline)
      pipeline = pPipeline.get(0)

      vkDestroyShaderModule(ctx.device, shaderModule, null)
      MemoryUtil.memFree(pShaderCode)
    } finally {
      stack.pop()
    }
  }

  private def createDescriptorPool(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val poolSizes = VkDescriptorPoolSize.calloc(1, stack)
      poolSizes.get(0)
        .`type`(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
        .descriptorCount(2)

      val poolInfo = VkDescriptorPoolCreateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO)
        .pPoolSizes(poolSizes)
        .maxSets(1)

      val pPool = stack.mallocLong(1)
      vkCreateDescriptorPool(ctx.device, poolInfo, null, pPool)
      descriptorPool = pPool.get(0)
    } finally {
      stack.pop()
    }
  }

  private def createDescriptorSets(): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val allocInfo = VkDescriptorSetAllocateInfo.calloc(stack)
        .sType(VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO)
        .descriptorPool(descriptorPool)
        .pSetLayouts(stack.longs(descriptorSetLayout))

      val pSet = stack.mallocLong(1)
      vkAllocateDescriptorSets(ctx.device, allocInfo, pSet)
      descriptorSet = pSet.get(0)
    } finally {
      stack.pop()
    }
  }

  def updateDescriptorSets(outputBuffer: Long, sceneBuffer: Long): Unit = {
    val stack = MemoryStack.stackPush()
    try {
      val bufferInfo0 = VkDescriptorBufferInfo.calloc(1, stack)
      bufferInfo0.get(0)
        .buffer(outputBuffer)
        .offset(0)
        .range(VK_WHOLE_SIZE)

      val bufferInfo1 = VkDescriptorBufferInfo.calloc(1, stack)
      bufferInfo1.get(0)
        .buffer(sceneBuffer)
        .offset(0)
        .range(VK_WHOLE_SIZE)

      val writes = VkWriteDescriptorSet.calloc(2, stack)
      writes.get(0)
        .sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
        .dstSet(descriptorSet)
        .dstBinding(0)
        .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
        .descriptorCount(1)
        .pBufferInfo(bufferInfo0)

      writes.get(1)
        .sType(VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
        .dstSet(descriptorSet)
        .dstBinding(1)
        .descriptorType(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
        .descriptorCount(1)
        .pBufferInfo(bufferInfo1)

      vkUpdateDescriptorSets(ctx.device, writes, null)
    } finally {
      stack.pop()
    }
  }

  def destroy(): Unit = {
    vkDestroyPipeline(ctx.device, pipeline, null)
    vkDestroyPipelineLayout(ctx.device, pipelineLayout, null)
    vkDestroyDescriptorSetLayout(ctx.device, descriptorSetLayout, null)
    vkDestroyDescriptorPool(ctx.device, descriptorPool, null)
  }
}
