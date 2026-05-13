package me.myot233.seclab.experimentmoduleservice.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import me.myot233.seclab.experimentmoduleservice.dto.CourseMutationRequest
import me.myot233.seclab.experimentmoduleservice.dto.CourseSummaryDto
import me.myot233.seclab.experimentmoduleservice.dto.ModuleMutationRequest
import me.myot233.seclab.experimentmoduleservice.dto.ModuleOverviewDto
import me.myot233.seclab.experimentmoduleservice.entity.CourseEntity
import me.myot233.seclab.experimentmoduleservice.entity.ModuleEntity
import me.myot233.seclab.experimentmoduleservice.repository.CourseRepository
import me.myot233.seclab.experimentmoduleservice.repository.ModuleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CatalogQueryService(
    private val courseRepository: CourseRepository,
    private val moduleRepository: ModuleRepository,
    private val objectMapper: ObjectMapper,
) {
    fun listCourses(): List<CourseSummaryDto> =
        courseRepository.findAll()
            .sortedBy { it.id }
            .map(::toCourseSummaryDto)

    fun listModules(): List<ModuleOverviewDto> =
        moduleRepository.findAll()
            .sortedBy { it.moduleId }
            .map(::toModuleOverviewDto)

    fun getCourse(id: Int): CourseSummaryDto =
        toCourseSummaryDto(
            courseRepository.findById(id).orElseThrow { NoSuchElementException("课程不存在: $id") }
        )

    @Transactional
    fun createCourse(request: CourseMutationRequest): CourseSummaryDto {
        validateCourseRequest(request)
        val saved = courseRepository.save(
            CourseEntity(
                id = courseRepository.findMaxId() + 1,
                courseName = request.courseName.trim(),
                courseDescription = request.courseDescription.trim(),
                difficulty = normalizeDifficulty(request.difficulty),
                imageUrl = request.imageUrl?.trim()?.takeIf { it.isNotEmpty() },
                instructor = request.teacherName?.trim()?.takeIf { it.isNotEmpty() },
                courseStatus = mapCourseStatusToDb(request.status),
                tags = stringifyStringList(request.tags),
                type = normalizeType(request.category),
            )
        )
        return toCourseSummaryDto(saved)
    }

    @Transactional
    fun updateCourse(id: Int, request: CourseMutationRequest): CourseSummaryDto {
        validateCourseRequest(request)
        val existing = courseRepository.findById(id).orElseThrow { NoSuchElementException("课程不存在: $id") }
        val saved = courseRepository.save(
            CourseEntity(
                id = existing.id,
                courseName = request.courseName.trim(),
                courseDescription = request.courseDescription.trim(),
                difficulty = normalizeDifficulty(request.difficulty),
                imageUrl = request.imageUrl?.trim()?.takeIf { it.isNotEmpty() },
                instructor = request.teacherName?.trim()?.takeIf { it.isNotEmpty() } ?: existing.instructor,
                courseStatus = mapCourseStatusToDb(request.status),
                tags = stringifyStringList(request.tags),
                type = normalizeType(request.category),
            )
        )
        return toCourseSummaryDto(saved)
    }

    @Transactional
    fun deleteCourse(id: Int) {
        if (!courseRepository.existsById(id)) {
            throw NoSuchElementException("课程不存在: $id")
        }
        courseRepository.deleteById(id)
    }

    @Transactional
    fun createModule(request: ModuleMutationRequest): ModuleOverviewDto {
        validateModuleRequest(request)
        val saved = moduleRepository.save(
            ModuleEntity(
                moduleId = moduleRepository.findMaxId() + 1,
                moduleName = request.moduleName.trim(),
                introduction = request.moduleDescription.trim(),
                difficulty = normalizeDifficulty(request.difficulty),
                imageId = request.image?.trim()?.toIntOrNull(),
                type = request.type?.trim()?.takeIf { it.isNotEmpty() },
            )
        )
        return toModuleOverviewDto(saved)
    }

    @Transactional
    fun updateModule(id: Int, request: ModuleMutationRequest): ModuleOverviewDto {
        validateModuleRequest(request)
        val existing = moduleRepository.findById(id).orElseThrow { NoSuchElementException("实验不存在: $id") }
        val saved = moduleRepository.save(
            ModuleEntity(
                moduleId = existing.moduleId,
                moduleName = request.moduleName.trim(),
                introduction = request.moduleDescription.trim(),
                difficulty = normalizeDifficulty(request.difficulty),
                imageId = request.image?.trim()?.toIntOrNull() ?: existing.imageId,
                type = request.type?.trim()?.takeIf { it.isNotEmpty() },
            )
        )
        return toModuleOverviewDto(saved)
    }

    @Transactional
    fun deleteModule(id: Int) {
        if (!moduleRepository.existsById(id)) {
            throw NoSuchElementException("实验不存在: $id")
        }
        moduleRepository.deleteById(id)
    }

    private fun toCourseSummaryDto(course: CourseEntity): CourseSummaryDto =
        CourseSummaryDto(
            id = course.id,
            name = course.courseName,
            description = course.courseDescription,
            difficulty = normalizeDifficulty(course.difficulty),
            imageUrl = course.imageUrl.orEmpty(),
            type = normalizeType(course.type),
            tags = parseStringList(course.tags),
            status = mapCourseStatus(course.courseStatus),
            teacherName = course.instructor?.takeIf { it.isNotBlank() },
            category = normalizeType(course.type),
            createTime = null,
        )

    private fun toModuleOverviewDto(module: ModuleEntity): ModuleOverviewDto =
        ModuleOverviewDto(
            id = module.moduleId,
            name = module.moduleName.orEmpty(),
            description = module.introduction.orEmpty(),
            difficulty = normalizeDifficulty(module.difficulty),
            type = normalizeModuleType(module.type),
            status = "available",
            estimatedTime = estimateDuration(module.difficulty),
            score = calculateScore(module.difficulty),
            courseId = null,
            image = module.imageId?.toString(),
        )

    private fun normalizeDifficulty(difficulty: Int?): Int = difficulty?.coerceIn(1, 5) ?: 3

    private fun mapCourseStatus(status: Int?): String =
        when (status) {
            null -> "available"
            0 -> "draft"
            1 -> "available"
            2 -> "archived"
            else -> "available"
        }

    private fun normalizeType(type: String?): String =
        type?.trim()?.takeIf { it.isNotEmpty() } ?: "web"

    private fun stringifyStringList(values: List<String>): String =
        values
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(",")

    private fun normalizeModuleType(type: String?): String {
        val parsed = parseStringList(type)
        return parsed.firstOrNull()
            ?: type?.trim()?.takeIf { it.isNotEmpty() }
            ?: "未分类模块"
    }

    private fun parseStringList(raw: String?): List<String> {
        val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList()
        return try {
            if (normalized.startsWith("[")) {
                objectMapper.readValue(normalized, object : TypeReference<List<String>>() {})
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            } else {
                normalized.split(",")
                    .map { it.trim().trim('"') }
                    .filter { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            normalized.split(",")
                .map { it.trim().trim('"') }
                .filter { it.isNotEmpty() }
        }
    }

    private fun estimateDuration(difficulty: Int?): String =
        when (normalizeDifficulty(difficulty)) {
            1 -> "1-2小时"
            2 -> "2-3小时"
            3 -> "3-4小时"
            4 -> "4-5小时"
            else -> "5小时"
        }

    private fun calculateScore(difficulty: Int?): Int =
        when (normalizeDifficulty(difficulty)) {
            1 -> 35
            2 -> 50
            3 -> 65
            4 -> 80
            else -> 95
        }

    private fun mapCourseStatusToDb(status: String?): Int =
        when (status?.trim()?.lowercase()) {
            "draft" -> 0
            "archived" -> 2
            else -> 1
        }

    private fun validateCourseRequest(request: CourseMutationRequest) {
        if (request.courseName.isBlank()) {
            throw IllegalArgumentException("课程名称不能为空")
        }
        if (request.courseDescription.isBlank()) {
            throw IllegalArgumentException("课程描述不能为空")
        }
    }

    private fun validateModuleRequest(request: ModuleMutationRequest) {
        if (request.moduleName.isBlank()) {
            throw IllegalArgumentException("实验名称不能为空")
        }
        if (request.moduleDescription.isBlank()) {
            throw IllegalArgumentException("实验描述不能为空")
        }
    }
}
