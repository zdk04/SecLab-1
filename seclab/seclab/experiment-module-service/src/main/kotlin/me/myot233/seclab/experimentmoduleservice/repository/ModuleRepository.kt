package me.myot233.seclab.experimentmoduleservice.repository

import me.myot233.seclab.experimentmoduleservice.entity.ModuleEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ModuleRepository : JpaRepository<ModuleEntity, Int> {
    @Query("select coalesce(max(m.moduleId), 0) from ModuleEntity m")
    fun findMaxId(): Int
}
