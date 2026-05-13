package me.myot233.seclab.userservice.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

class LoginRequest {
    @field:NotBlank(message = "学号不能为空")
    @field:Size(max = 13, message = "学号不能超过13个字符")
    var userStudentNumber: String? = null

    @field:NotBlank(message = "密码不能为空")
    var userPassword: String? = null
}

class RegisterRequest {
    @field:NotBlank(message = "学号不能为空")
    @field:Size(max = 13, message = "学号不能超过13个字符")
    var userStudentNumber: String? = null

    @field:NotBlank(message = "密码不能为空")
    @field:Size(min = 6, max = 72, message = "密码长度必须在6到72个字符之间")
    var userPassword: String? = null

    @field:NotBlank(message = "姓名不能为空")
    var userName: String? = null

    @field:NotBlank(message = "邮箱不能为空")
    @field:Email(message = "邮箱格式不正确")
    var userEmail: String? = null

    @field:Size(max = 11, message = "手机号不能超过11个字符")
    var userTel: String? = null

    var userAcademy: String? = null
    var userClass: String? = null
    var userImage: String? = null
    var classId: Long? = null
    var userGender: Int? = null
}

class UserUpdateRequest {
    var userId: Long? = null
    var userStudentNumber: String? = null
    var userPassword: String? = null

    @field:Size(max = 11, message = "手机号不能超过11个字符")
    var userTel: String? = null

    var userImage: String? = null
    var userName: String? = null
    var userAcademy: String? = null
    var userClass: String? = null
    var userEmail: String? = null
    var userGender: Int? = null
    var classId: Long? = null
}

data class LoginResponse(
    val loginData: LoginData,
)

data class LoginData(
    val userId: Long,
    val userStudentNumber: String,
    val userImage: String?,
    val userName: String?,
    val classId: Long?,
    val className: String?,
    val role: String,
    val status: String,
    val token: String,
)

data class UserProfileResponse(
    val userId: Long,
    val userStudentNumber: String,
    val userTel: String?,
    val userImage: String?,
    val userName: String?,
    val userAcademy: String?,
    val userClass: String?,
    val userEmail: String?,
    val userGender: Int?,
    val classId: Long?,
    val createTime: String?,
    val role: String,
    val status: String,
)

data class AdminUserListItemResponse(
    val userId: Long,
    val userStudentNumber: String,
    val userName: String?,
    val userAcademy: String?,
    val userClass: String?,
    val userEmail: String?,
    val userTel: String?,
    val userGender: Int?,
    val classId: Long?,
    val createTime: String?,
    val status: String,
)

data class AdminUserListData(
    val list: List<AdminUserListItemResponse>,
    val total: Long,
    val page: Int,
    val pageSize: Int,
)

class AdminUserCreateRequest {
    @field:NotBlank(message = "学号不能为空")
    @field:Size(max = 13, message = "学号不能超过13个字符")
    var userStudentNumber: String? = null

    @field:NotBlank(message = "姓名不能为空")
    var userName: String? = null

    @field:Size(max = 11, message = "手机号不能超过11个字符")
    var userTel: String? = null

    @field:Email(message = "邮箱格式不正确")
    var userEmail: String? = null

    var userAcademy: String? = null
    var userClass: String? = null
    var classId: Long? = null
    var userGender: Int? = null
}

class AdminUserUpdateRequest {
    @field:NotBlank(message = "姓名不能为空")
    var userName: String? = null

    @field:Size(max = 11, message = "手机号不能超过11个字符")
    var userTel: String? = null

    @field:Email(message = "邮箱格式不正确")
    var userEmail: String? = null

    var userAcademy: String? = null
    var userClass: String? = null
    var classId: Long? = null
    var userGender: Int? = null
}
