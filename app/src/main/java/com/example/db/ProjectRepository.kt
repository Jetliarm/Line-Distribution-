package com.example.db

import android.util.Log
import com.example.model.ProjectData
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.io.IOException

sealed class RepositoryResult<out T> {
    data class Success<T>(val data: T) : RepositoryResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : RepositoryResult<Nothing>()
}

class ProjectRepository(private val projectDao: ProjectDao) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ProjectData::class.java)

    val allProjectsFlow: Flow<List<ProjectEntry>> = projectDao.getAllProjectsFlow()

    fun deserializeProjectData(json: String): RepositoryResult<ProjectData> {
        return try {
            val data = adapter.fromJson(json)
            if (data != null) {
                RepositoryResult.Success(data)
            } else {
                RepositoryResult.Error("Failed to parse project data: result was null")
            }
        } catch (e: JsonDataException) {
            Log.e(TAG, "Malformed project JSON structure", e)
            RepositoryResult.Error("Project data is corrupted: ${e.message}", e)
        } catch (e: JsonEncodingException) {
            Log.e(TAG, "Invalid JSON encoding", e)
            RepositoryResult.Error("Project data has invalid encoding: ${e.message}", e)
        } catch (e: IOException) {
            Log.e(TAG, "IO error reading project JSON", e)
            RepositoryResult.Error("Failed to read project data: ${e.message}", e)
        }
    }

    fun serializeProjectData(data: ProjectData): String {
        return adapter.toJson(data)
    }

    suspend fun insertProject(name: String, data: ProjectData): RepositoryResult<Long> {
        return try {
            val json = serializeProjectData(data)
            val entry = ProjectEntry(name = name, jsonContent = json, lastModified = System.currentTimeMillis())
            val id = projectDao.insertProject(entry)
            RepositoryResult.Success(id)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to insert project '$name'", e)
            RepositoryResult.Error("Failed to save project: ${e.message}", e)
        }
    }

    suspend fun updateProject(id: Int, name: String, data: ProjectData): RepositoryResult<Unit> {
        return try {
            val json = serializeProjectData(data)
            val entry = ProjectEntry(id = id, name = name, jsonContent = json, lastModified = System.currentTimeMillis())
            projectDao.updateProject(entry)
            RepositoryResult.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update project id=$id", e)
            RepositoryResult.Error("Failed to update project: ${e.message}", e)
        }
    }

    suspend fun deleteProjectById(id: Int): RepositoryResult<Unit> {
        return try {
            projectDao.deleteProjectById(id)
            RepositoryResult.Success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete project id=$id", e)
            RepositoryResult.Error("Failed to delete project: ${e.message}", e)
        }
    }

    suspend fun getProjectById(id: Int): RepositoryResult<ProjectEntry?> {
        return try {
            val entry = projectDao.getProjectById(id)
            RepositoryResult.Success(entry)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch project id=$id", e)
            RepositoryResult.Error("Failed to load project: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "ProjectRepository"
    }
}
