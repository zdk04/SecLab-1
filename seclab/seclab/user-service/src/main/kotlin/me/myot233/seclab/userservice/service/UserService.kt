package me.myot233.seclab.userservice.service

import me.myot233.seclab.userservice.dto.AdminUserListData
import me.myot233.seclab.userservice.dto.AdminUserCreateRequest
import me.myot233.seclab.userservice.dto.AdminUserListItemResponse
import me.myot233.seclab.userservice.dto.AdminUserUpdateRequest
import me.myot233.seclab.userservice.dto.LoginData
import me.myot233.seclab.userservice.dto.LoginRequest
import me.myot233.seclab.userservice.dto.LoginResponse
import me.myot233.seclab.userservice.dto.RegisterRequest
import me.myot233.seclab.userservice.dto.UserProfileResponse
import me.myot233.seclab.userservice.dto.UserUpdateRequest
import me.myot233.seclab.userservice.entity.SchoolClassEntity
import me.myot233.seclab.userservice.entity.UserEntity
import me.myot233.seclab.userservice.exception.ApiException
import me.myot233.seclab.userservice.repository.SchoolClassRepository
import me.myot233.seclab.userservice.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.format.DateTimeFormatter

@Service
class UserService(
    private val userRepository: UserRepository,
    private val classRepository: SchoolClassRepository,
    private val passwordService: PasswordService,
    private val jwtTokenService: JwtTokenService,
) {
    @Transactional
    fun login(request: LoginRequest): LoginResponse {
        val studentNumber = normalizeRequired(request.userStudentNumber, "学号")
        val password = normalizeRequired(request.userPassword, "密码")
        val user = userRepository.findByUserStudentNumber(studentNumber)
            ?: throw ApiException(401, "学号或密码错误", HttpStatus.UNAUTHORIZED)

        if (user.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        val checkResult = passwordService.verify(password, user.userPassword)
        if (!checkResult.matched) {
            throw ApiException(401, "学号或密码错误", HttpStatus.UNAUTHORIZED)
        }

        if (checkResult.shouldUpgrade) {
            user.userPassword = passwordService.encode(password)
        }

        val token = jwtTokenService.generate(user)
        return LoginResponse(loginData = user.toLoginData(token))
    }

    @Transactional
    fun register(request: RegisterRequest) {
        val studentNumber = normalizeRequired(request.userStudentNumber, "学号")
        val password = normalizeRequired(request.userPassword, "密码")
        val userName = normalizeRequired(request.userName, "姓名")
        val userEmail = normalizeRequired(request.userEmail, "邮箱")

        if (studentNumber.length > 13) {
            throw ApiException(400, "学号不能超过13个字符")
        }
        if (password.length < 6) {
            throw ApiException(400, "密码长度不能少于6个字符")
        }
        if (password.length > 72) {
            throw ApiException(400, "密码长度不能超过72个字符")
        }
        if (userRepository.existsByUserStudentNumber(studentNumber)) {
            throw ApiException(400, "注册失败：学号已存在")
        }

        val user = UserEntity(
            userStudentNumber = studentNumber,
            userPassword = passwordService.encode(password),
            userTel = normalizeOptional(request.userTel),
            userImage = normalizeImage(request.userImage),
            userName = userName,
            userAcademy = normalizeOptional(request.userAcademy),
            userEmail = userEmail,
            userGender = request.userGender ?: 2,
            classInfo = resolveClass(request.classId, request.userClass),
            isAdmin = false,
            isDeleted = 0,
        )
        userRepository.save(user)
    }

    @Transactional(readOnly = true)
    fun getProfile(token: String?): UserProfileResponse {
        val payload = jwtTokenService.parse(token)
        val user = userRepository.findById(payload.userId).orElseThrow {
            ApiException(404, "用户不存在", HttpStatus.NOT_FOUND)
        }
        if (user.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }
        return user.toProfileResponse()
    }

    @Transactional
    fun updateProfile(token: String?, request: UserUpdateRequest): UserProfileResponse {
        val payload = jwtTokenService.parse(token)
        val user = userRepository.findById(payload.userId).orElseThrow {
            ApiException(404, "用户不存在", HttpStatus.NOT_FOUND)
        }
        if (user.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        normalizeOptional(request.userName)?.let { user.userName = it }
        normalizeOptional(request.userTel)?.let { user.userTel = it }
        normalizeOptional(request.userAcademy)?.let { user.userAcademy = it }
        normalizeOptional(request.userEmail)?.let { user.userEmail = it }
        request.userGender?.let { user.userGender = it }
        request.userImage?.let { user.userImage = normalizeImage(it) }

        if (request.classId != null || !request.userClass.isNullOrBlank()) {
            user.classInfo = resolveClass(request.classId, request.userClass)
        }

        return user.toProfileResponse()
    }

    @Transactional(readOnly = true)
    fun listStudentsForAdmin(
        token: String?,
        page: Int,
        pageSize: Int,
        keyword: String?,
        academy: String?,
        className: String?,
        classId: Long?,
        status: String?,
    ): AdminUserListData {
        val currentUser = requireAdminUser(token)
        if (currentUser.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        if (page < 1) {
            throw ApiException(400, "page 必须大于等于 1")
        }
        if (pageSize !in 1..200) {
            throw ApiException(400, "pageSize 必须在 1 到 200 之间")
        }

        val pageable = PageRequest.of(
            page - 1,
            pageSize,
            Sort.by(
                Sort.Order.desc("createTime"),
                Sort.Order.desc("userId"),
            ),
        )

        val deletedFlag = normalizeStatusFilter(status)
        val students = userRepository.searchStudentsForAdmin(
            keyword = normalizeOptional(keyword),
            academy = normalizeOptional(academy),
            className = normalizeOptional(className),
            classId = classId?.takeIf { it > 0 },
            deletedFlag = deletedFlag,
            pageable = pageable,
        )

        return AdminUserListData(
            list = students.content.map { it.toAdminUserListItemResponse() },
            total = students.totalElements,
            page = page,
            pageSize = pageSize,
        )
    }

    @Transactional
    fun createStudentForAdmin(token: String?, request: AdminUserCreateRequest): AdminUserListItemResponse {
        val currentUser = requireAdminUser(token)
        if (currentUser.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        val studentNumber = normalizeRequired(request.userStudentNumber, "学号")
        val userName = normalizeRequired(request.userName, "姓名")
        val userEmail = normalizeEmail(request.userEmail)
        val userTel = normalizePhone(request.userTel)

        if (studentNumber.length > 13) {
            throw ApiException(400, "学号不能超过13个字符")
        }
        if (userRepository.existsByUserStudentNumber(studentNumber)) {
            throw ApiException(400, "创建失败：学号已存在")
        }

        val saved = userRepository.save(
            UserEntity(
                userStudentNumber = studentNumber,
                userPassword = passwordService.encode(DEFAULT_RESET_PASSWORD),
                userTel = userTel,
                userImage = "/example.png",
                userName = userName,
                userAcademy = normalizeOptional(request.userAcademy),
                userEmail = userEmail,
                userGender = normalizeGender(request.userGender),
                classInfo = resolveClass(request.classId, request.userClass),
                isAdmin = false,
                isDeleted = 0,
            )
        )

        return saved.toAdminUserListItemResponse()
    }

    @Transactional
    fun updateStudentForAdmin(token: String?, userId: Long, request: AdminUserUpdateRequest): AdminUserListItemResponse {
        val currentUser = requireAdminUser(token)
        if (currentUser.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        val user = requireManageableStudent(userId)
        user.userName = normalizeRequired(request.userName, "姓名")
        user.userTel = normalizePhone(request.userTel)
        user.userAcademy = normalizeOptional(request.userAcademy)
        user.userEmail = normalizeEmail(request.userEmail)
        user.userGender = normalizeGender(request.userGender)

        if (request.classId != null || !request.userClass.isNullOrBlank()) {
            user.classInfo = resolveClass(request.classId, request.userClass)
        }

        return user.toAdminUserListItemResponse()
    }

    @Transactional
    fun deleteStudentForAdmin(token: String?, userId: Long) {
        val currentUser = requireAdminUser(token)
        if (currentUser.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        val user = requireManageableStudent(userId)
        user.isDeleted = 1
    }

    @Transactional
    fun resetStudentPasswordForAdmin(token: String?, userId: Long) {
        val currentUser = requireAdminUser(token)
        if (currentUser.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }

        val user = requireManageableStudent(userId)
        user.userPassword = passwordService.encode(DEFAULT_RESET_PASSWORD)
    }

    private fun resolveClass(classId: Long?, className: String?): SchoolClassEntity {
        if (classId != null && classId > 0) {
            val existingClass = classRepository.findById(classId).orElse(null)
            if (existingClass != null) {
                return existingClass
            }
        }

        val normalizedClassName = normalizeOptional(className) ?: "默认班级"
        return classRepository.findFirstByClassName(normalizedClassName)
            ?: classRepository.save(
                SchoolClassEntity(
                    className = normalizedClassName,
                    classDetail = "user-service自动创建",
                    isEnd = 0,
                ),
            )
    }

    private fun normalizeRequired(value: String?, fieldName: String): String =
        normalizeOptional(value) ?: throw ApiException(400, "${fieldName}不能为空")

    private fun normalizeOptional(value: String?): String? =
        value?.trim()?.takeIf { it.isNotEmpty() }

    private fun normalizeImage(value: String?): String? {
        val normalized = normalizeOptional(value) ?: return null
        return if (normalized.length <= 255) normalized else "/example.png"
    }

    private fun normalizeStatusFilter(status: String?): Int? {
        val normalized = normalizeOptional(status)?.lowercase() ?: return 0
        return when (normalized) {
            "all" -> null
            "active", "enabled", "normal" -> 0
            "disabled", "inactive", "locked" -> 1
            else -> throw ApiException(400, "status 仅支持 active 或 disabled")
        }
    }

    private fun normalizePhone(value: String?): String? {
        val normalized = normalizeOptional(value) ?: return null
        if (normalized.length > 11) {
            throw ApiException(400, "手机号不能超过11个字符")
        }
        return normalized
    }

    private fun normalizeEmail(value: String?): String? {
        val normalized = normalizeOptional(value) ?: return null
        if (!normalized.contains("@")) {
            throw ApiException(400, "邮箱格式不正确")
        }
        return normalized
    }

    private fun normalizeGender(value: Int?): Int {
        val normalized = value ?: 2
        if (normalized !in listOf(0, 1, 2)) {
            throw ApiException(400, "性别仅支持 0、1、2")
        }
        return normalized
    }

    private fun requireAdminUser(token: String?): UserEntity {
        val payload = jwtTokenService.parse(token)
        val user = userRepository.findById(payload.userId).orElseThrow {
            ApiException(404, "用户不存在", HttpStatus.NOT_FOUND)
        }
        if (user.isDeleted == 1) {
            throw ApiException(403, "账号已被禁用", HttpStatus.FORBIDDEN)
        }
        if (user.isAdmin != true) {
            throw ApiException(403, "仅管理员可访问教师端学生列表", HttpStatus.FORBIDDEN)
        }
        return user
    }

    private fun requireManageableStudent(userId: Long): UserEntity {
        val user = userRepository.findById(userId).orElseThrow {
            ApiException(404, "用户不存在", HttpStatus.NOT_FOUND)
        }
        if (user.isAdmin == true) {
            throw ApiException(403, "管理员账号不支持在学生管理中操作", HttpStatus.FORBIDDEN)
        }
        if (user.isDeleted == 1) {
            throw ApiException(400, "该账号已被删除", HttpStatus.BAD_REQUEST)
        }
        return user
    }

    private companion object {
        const val DEFAULT_RESET_PASSWORD = "123456"
    }

    private fun UserEntity.toLoginData(token: String): LoginData =
        LoginData(
            userId = userId ?: 0,
            userStudentNumber = userStudentNumber,
            userImage = userImage,
            userName = userName,
            classId = classInfo?.classId,
            className = classInfo?.className,
            role = if (isAdmin == true) "admin" else "student",
            status = if (isDeleted == 1) "disabled" else "active",
            token = token,
        )

    private fun UserEntity.toProfileResponse(): UserProfileResponse =
        UserProfileResponse(
            userId = userId ?: 0,
            userStudentNumber = userStudentNumber,
            userTel = userTel,
            userImage = userImage,
            userName = userName,
            userAcademy = userAcademy,
            userClass = classInfo?.className,
            userEmail = userEmail,
            userGender = userGender,
            classId = classInfo?.classId,
            createTime = createTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            role = if (isAdmin == true) "admin" else "student",
            status = if (isDeleted == 1) "disabled" else "active",
        )

    private fun UserEntity.toAdminUserListItemResponse(): AdminUserListItemResponse =
        AdminUserListItemResponse(
            userId = userId ?: 0,
            userStudentNumber = userStudentNumber,
            userName = userName,
            userAcademy = userAcademy,
            userClass = classInfo?.className,
            userEmail = userEmail,
            userTel = userTel,
            userGender = userGender,
            classId = classInfo?.classId,
            createTime = createTime?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            status = if (isDeleted == 1) "disabled" else "active",
        )
}
