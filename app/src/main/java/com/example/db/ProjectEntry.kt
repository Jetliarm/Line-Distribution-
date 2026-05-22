package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val jsonContent: String,
    val lastModified: Long = System.currentTimeMillis()
)
