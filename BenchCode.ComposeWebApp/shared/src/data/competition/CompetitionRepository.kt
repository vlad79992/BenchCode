package org.codebench.composewebapp.data.competition

import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.codebench.composewebapp.core.config.getBaseUrl
import org.codebench.composewebapp.data.auth.AuthRepository

@Serializable
internal data class CompetitionSummary(
    val id: String,
    val name: String,
    val description: String? = null,
    val status: Int? = null,
    val deadline: String? = null,
    val permission: Int? = null,
    val defaultTimeLimitMs: Int = 1000,
    val defaultMemoryLimitMb: Int = 256,
    val createdAt: String? = null,
)

@Serializable
internal data class TaskSummary(
    val id: Int,
    val name: String,
    val status: String,
    val orderNo: Int = 0,
    val allowedLanguages: List<Int> = emptyList(),
    val publicTestsCount: Int = 0,
)

@Serializable
internal data class PublicExample(
    val inputText: String? = null,
    val expectedOutputText: String? = null,
)

@Serializable
internal data class TaskDetails(
    val name: String,
    val statementMarkdown: String,
    val timeLimitMs: Int,
    val memoryLimitMb: Int,
    val allowedLanguages: List<Int>,
    val publicTests: List<PublicExample> = emptyList(),
)

@Serializable
internal data class Submission(
    val id: Int,
    val status: Int,
    val verdict: Int? = null,
    val timeMs: Int? = null,
    val memoryKb: Int? = null,
    val compilerOutput: String? = null,
    val isLate: Boolean = false,
    val testResults: List<SubmissionTestResult> = emptyList(),
    val language: Int? = null,
    val submittedAt: String? = null,
    val code: String? = null,
    val competitionId: String? = null,
    val taskId: Int? = null,
)

@Serializable internal data class CompetitionLeaderboard(val rows: List<CompetitionRank>)

@Serializable
internal data class CompetitionRank(
    val place: Int,
    val userId: String,
    val solvedTasks: Int,
    val timeMs: Int,
    val memoryKb: Int,
)

@Serializable internal data class SubmissionTestResult(val verdict: Int)

@Serializable private data class JoinRequest(val code: String)

@Serializable private data class SubmitRequest(val language: Int, val code: String)

@Serializable
internal data class CreateCompetitionRequest(
    val name: String,
    val description: String? = null,
    val deadline: String? = null,
    val weightTime: Double = 0.5,
    val weightMemory: Double = 0.5,
    val defaultTimeLimitMs: Int = 1000,
    val defaultMemoryLimitMb: Int = 256,
)

@Serializable
internal data class CreateTaskRequest(
    val name: String,
    val orderNo: Int,
    val statementMarkdown: String,
    val timeLimitMs: Int,
    val memoryLimitMb: Int,
    val allowedLanguages: List<Int>,
    val tests: List<CreateTestRequest>,
    val checker: Int = 0,
)

@Serializable
internal data class CreateTestRequest(
    val orderNo: Int,
    val isPublic: Boolean,
    val inputText: String,
    val expectedOutputText: String,
)

@Serializable private data class PublicTestStatus(val status: String)

@Serializable private data class ApiError(val message: String? = null)

internal class CompetitionRepository(
    private val client: HttpClient,
    private val auth: AuthRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun join(code: String): CompetitionSummary =
        request("/competitions/join", json.encodeToString(JoinRequest(code)))

    suspend fun myCompetitions(scope: String): List<CompetitionSummary> =
        request("/me/competitions?scope=$scope")

    suspend fun create(draft: CreateCompetitionRequest): CompetitionSummary =
        request("/competitions", json.encodeToString(draft))

    suspend fun createTask(id: String, task: CreateTaskRequest): TaskSummary =
        request(path(id), json.encodeToString(task))

    suspend fun publish(id: String) {
        checkedResponse("/competitions/${id.encodeURLPathPart()}/publish", HttpMethod.Post)
    }

    suspend fun deleteTask(id: String, taskId: Int) {
        checkedResponse("${path(id)}/$taskId", HttpMethod.Delete)
    }

    suspend fun competition(id: String): CompetitionSummary =
        request("/competitions/${id.encodeURLPathPart()}")

    suspend fun tasks(id: String): List<TaskSummary> = request(path(id))

    suspend fun task(id: String, taskId: Int): TaskDetails = request("${path(id)}/$taskId")

    suspend fun submit(id: String, taskId: Int, language: Int, code: String): Submission =
        request("${path(id)}/$taskId/submit", json.encodeToString(SubmitRequest(language, code)))

    suspend fun submission(id: String, taskId: Int, submissionId: Int): Submission =
        request("${path(id)}/$taskId/submissions/$submissionId")

    suspend fun leaderboard(id: String): CompetitionLeaderboard =
        request("/competitions/${id.encodeURLPathPart()}/leaderboard")

    suspend fun mySubmissions(page: Int): List<Submission> = request("/me/submissions?page=$page")

    suspend fun myTaskSubmissions(id: String, taskId: Int, page: Int): List<Submission> =
        request(
            "/me/submissions?competitionId=${id.encodeURLQueryComponent()}&taskId=$taskId&page=$page"
        )

    suspend fun testPublic(id: String, taskId: Int, language: Int, code: String) {
        request<PublicTestStatus>(
            "${path(id)}/$taskId/test",
            json.encodeToString(SubmitRequest(language, code)),
        )
    }

    private fun path(id: String) = "/competitions/${id.encodeURLPathPart()}/tasks"

    private suspend inline fun <reified T> request(path: String, body: String? = null): T =
        json.decodeFromString(
            checkedResponse(path, if (body == null) HttpMethod.Get else HttpMethod.Post, body)
        )

    private suspend fun checkedResponse(
        path: String,
        verb: HttpMethod,
        body: String? = null,
    ): String {
        val token = auth.session?.accessToken ?: error("Войдите в BenchCode заново")

        suspend fun send(accessToken: String) =
            client.request("${getBaseUrl()}/api$path") {
                method = verb
                bearerAuth(accessToken)
                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }

        var response = send(token)
        if (response.status == HttpStatusCode.Unauthorized) {
            auth.refreshAccessToken(token)?.let { refreshedToken ->
                response = send(refreshedToken)
            }
        }

        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val message = runCatching { json.decodeFromString<ApiError>(text).message }.getOrNull()
            error(
                message
                    ?: when (response.status.value) {
                        401 -> "Сессия закончилась. Войдите заново"
                        403 -> "Нет доступа к соревнованию"
                        404 -> "Соревнование или задача не найдены"
                        429 -> "Слишком много запросов. Попробуйте позже"
                        else -> "Сервер не смог обработать запрос"
                    }
            )
        }
        return text
    }
}
