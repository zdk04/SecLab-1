package me.myot233.seclab.userservice.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import java.time.LocalDateTime

@Service
class ProfileService(
    restClientBuilder: RestClient.Builder,
    @Value("\${seclab.profile.agent-base-url:http://localhost:8010}")
    agentBaseUrl: String,
) {
    private val restClient: RestClient = restClientBuilder
        .baseUrl(agentBaseUrl.trimEnd('/'))
        .build()

    private val mapType = object : ParameterizedTypeReference<Map<String, Any?>>() {}

    @Deprecated("Use ai-agent-service event APIs directly. This compatibility path forwards without local persistence.")
    fun saveEvent(eventMap: Map<String, Any?>, userId: Long): Map<String, Any?> {
        val eventType = normalizeEventType(eventMap["event_type"] ?: eventMap["eventType"])
        val payload = eventMap.toMutableMap().apply {
            this["event_type"] = eventType
            this["user_id"] = this["user_id"] ?: userId
            this["source"] = this["source"] ?: "user-service-deprecated-profile-api"
            this["event_time"] = this["event_time"] ?: LocalDateTime.now().toString()
        }

        return post(eventEndpoint(eventType), payload)
    }

    @Deprecated("Use ai-agent-service /api/profile/rebuild/{userId}.")
    fun recalculateStudentProfile(userId: Long): Map<String, Any?> =
        post("/api/profile/rebuild/$userId", emptyMap<String, Any?>())

    @Deprecated("Use ai-agent-service /api/profile/{userId}/latest.")
    fun getProfile(userId: Long): Map<String, Any?> =
        get("/api/profile/$userId/latest")

    private fun get(uri: String): Map<String, Any?> =
        restClient.get()
            .uri(uri)
            .retrieve()
            .body(mapType)
            ?: emptyMap()

    private fun post(uri: String, payload: Map<String, Any?>): Map<String, Any?> =
        restClient.post()
            .uri(uri)
            .body(payload)
            .retrieve()
            .body(mapType)
            ?: emptyMap()

    private fun normalizeEventType(raw: Any?): String =
        raw?.toString()
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.isNotEmpty() }
            ?: "PROGRESS_UPDATE"

    private fun eventEndpoint(eventType: String): String =
        when (eventType) {
            "AI_ASK", "AI_INTERACTION" -> "/api/events/ai-interaction"
            "FLAG_SUBMIT", "FLAG_SUBMITTED" -> "/api/events/flag-submit"
            "LAB_START" -> "/api/events/lab-start"
            "LAB_STOP" -> "/api/events/lab-stop"
            "QUESTION_SUBMIT", "QUESTION_SUBMITTED" -> "/api/events/question-submit"
            "COMMAND_EXEC" -> "/api/events/command-exec"
            "FILE_CHANGE" -> "/api/events/file-change"
            "ERROR_EVENT" -> "/api/events/error"
            "HINT_REQUEST" -> "/api/events/hint-request"
            "TIMER_MILESTONE" -> "/api/events/timer-milestone"
            "TIMER_EXPIRED" -> "/api/events/timer-expired"
            else -> "/api/events/progress-update"
        }
}
