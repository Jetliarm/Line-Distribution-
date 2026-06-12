package com.example

import com.example.db.ProjectDao
import com.example.db.ProjectEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProjectDao : ProjectDao {
    private val projects = mutableListOf<ProjectEntry>()
    private val projectsFlow = MutableStateFlow<List<ProjectEntry>>(emptyList())
    private var nextId = 1

    override fun getAllProjectsFlow(): Flow<List<ProjectEntry>> = projectsFlow

    override suspend fun insertProject(project: ProjectEntry): Long {
        val id = nextId++
        val entry = project.copy(id = id)
        projects.add(entry)
        projectsFlow.value = projects.toList()
        return id.toLong()
    }

    override suspend fun updateProject(project: ProjectEntry) {
        val index = projects.indexOfFirst { it.id == project.id }
        if (index != -1) {
            projects[index] = project
            projectsFlow.value = projects.toList()
        }
    }

    override suspend fun deleteProject(project: ProjectEntry) {
        projects.removeAll { it.id == project.id }
        projectsFlow.value = projects.toList()
    }

    override suspend fun deleteProjectById(id: Int) {
        projects.removeAll { it.id == id }
        projectsFlow.value = projects.toList()
    }

    override suspend fun getProjectById(id: Int): ProjectEntry? {
        return projects.find { it.id == id }
    }
}
