package com.example.db

import com.example.model.ProjectData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ProjectData::class.java)

    val allProjectsFlow: Flow<List<ProjectEntry>> = projectDao.getAllProjectsFlow()

    fun deserializeProjectData(json: String): ProjectData? {
        return try {
            adapter.fromJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun serializeProjectData(data: ProjectData): String {
        return adapter.toJson(data)
    }

    suspend fun insertProject(name: String, data: ProjectData): Long {
        val json = serializeProjectData(data)
        val entry = ProjectEntry(name = name, jsonContent = json, lastModified = System.currentTimeMillis())
        return projectDao.insertProject(entry)
    }

    suspend fun updateProject(id: Int, name: String, data: ProjectData) {
        val json = serializeProjectData(data)
        val entry = ProjectEntry(id = id, name = name, jsonContent = json, lastModified = System.currentTimeMillis())
        projectDao.updateProject(entry)
    }

    suspend fun deleteProjectById(id: Int) {
        projectDao.deleteProjectById(id)
    }

    suspend fun getProjectById(id: Int): ProjectEntry? {
        return projectDao.getProjectById(id)
    }
}
