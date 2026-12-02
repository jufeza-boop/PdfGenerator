package com.example.data

expect class WorkspaceManager {
    fun saveWorkspaceUri(uri: String)
    fun getWorkspaceUri(): String?
    fun getAccessor(): WorkspaceAccessor?
    fun getAccessorForUri(uri: String): WorkspaceAccessor?
}
