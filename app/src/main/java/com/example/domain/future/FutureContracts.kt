package com.example.domain.future

/**
 * Phase 2/3 extension contract for optional Shizuku integration.
 * Intentionally unimplemented in Phase 1 (Standard Accessibility Mode).
 */
interface ShizukuIntegrationContract {
    val isAvailable: Boolean
    val isPermissionGranted: Boolean
    suspend fun checkBinderStatus(): Boolean
}

/**
 * Phase 2/3 extension contract for optional Root shell backend integration.
 * Intentionally unimplemented in Phase 1 (Standard Accessibility Mode).
 */
interface RootIntegrationContract {
    val isRootDetected: Boolean
    suspend fun probeCapability(): Boolean
}

/**
 * Phase 2/3 extension contract for multi-step conditional Workflow Engine.
 * Intentionally unimplemented in Phase 1 (Standard Accessibility Mode).
 */
interface WorkflowEngineContract {
    val engineVersion: String
    suspend fun validateWorkflowId(workflowId: Long): Boolean
}
