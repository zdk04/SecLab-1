package me.myot233.seclab.experimentmoduleservice.controller

import me.myot233.seclab.experimentmoduleservice.dto.ApiResponse
import me.myot233.seclab.experimentmoduleservice.dto.CourseMutationRequest
import me.myot233.seclab.experimentmoduleservice.dto.CourseSummaryDto
import me.myot233.seclab.experimentmoduleservice.service.CatalogQueryService
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/course")
class CourseController(
    private val catalogQueryService: CatalogQueryService,
) {
    @GetMapping("/overview-list")
    fun overviewList(): ApiResponse<List<CourseSummaryDto>> =
        ApiResponse.success(catalogQueryService.listCourses())

    @GetMapping("/{id}")
    fun detail(@PathVariable id: Int): ApiResponse<CourseSummaryDto> =
        ApiResponse.success(catalogQueryService.getCourse(id))

    @PostMapping
    fun create(@RequestBody request: CourseMutationRequest): ApiResponse<CourseSummaryDto> =
        ApiResponse.success(catalogQueryService.createCourse(request), "课程创建成功")

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Int,
        @RequestBody request: CourseMutationRequest,
    ): ApiResponse<CourseSummaryDto> =
        ApiResponse.success(catalogQueryService.updateCourse(id, request), "课程更新成功")

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Int): ApiResponse<Unit> {
        catalogQueryService.deleteCourse(id)
        return ApiResponse.success(Unit, "课程删除成功")
    }
}
