package org.codebench.composewebapp.data.competition

import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import kotlinx.serialization.SerialName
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
    @SerialName("endTime") val deadline: String? = null,
    val permission: Int? = null,
    val defaultTimeLimitMs: Int = 1000,
    val defaultMemoryLimitMb: Int = 256,
    @SerialName("versionCreatedAt") val createdAt: String? = null,
)

@Serializable
internal data class TaskSummary(
    val id: String,
    val name: String,
    val status: String,
    val orderNo: Int = 0,
    val allowedLanguages: List<Int> = listOf(0, 1, 2),
    val publicTestsCount: Int = 0,
    val isArchived: Boolean = false,
    val isSolved: Boolean = false,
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
    val id: String,
    val status: Int,
    val verdict: Int? = null,
    val timeMs: Int? = null,
    val memoryKb: Int? = null,
    val compilerOutput: String? = null,
    val testResults: List<SubmissionTestResult> = emptyList(),
    val userId: String? = null,
    val displayName: String? = null,
    val language: Int? = null,
    val submittedAt: String? = null,
    val code: String? = null,
    val competitionId: String? = null,
    val taskId: String? = null,
    val taskName: String? = null,
    val competitionName: String? = null,
)

@Serializable
internal data class CompetitionLeaderboard(
    val competitionId: String,
    val version: Int,
    val participants: List<LeaderboardParticipant>,
    val tasks: List<LeaderboardTask>,
)

@Serializable
internal data class LeaderboardParticipant(
    val userId: String,
    val submissions: List<LeaderboardSubmission>,
    val displayName: String? = null,
)

@Serializable
internal data class LeaderboardTask(
    val taskId: String,
    val orderNo: Int,
    val name: String,
    val totalTests: Int? = null,
)

@Serializable
internal data class LeaderboardSubmission(
    val submissionId: String,
    val taskId: String,
    val submittedAt: String,
    val verdict: Int? = null,
    val timeMilliseconds: Double? = null,
    val memoryBytes: Long? = null,
    val passedTests: Int? = null,
)

@Serializable
internal data class SubmissionTestResult(
    val verdict: Int,
    val testOrderNo: Int? = null,
)

@Serializable
internal data class CreateCompetitionRequest(
    val name: String,
    val description: String? = null,
    val deadline: String? = null,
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

@Serializable private data class ApiError(val message: String? = null)

@Serializable
private data class CreateCompetitionApiRequest(
    val name: String,
    val description: String?,
    val endTime: String?,
)

@Serializable
private data class CreateTaskApiRequest(
    val name: String,
    val orderNo: Int,
    val description: String,
    val timeLimitMs: Int,
    val memoryLimitMb: Int,
    val allowedLanguages: List<Int>,
)

@Serializable
private data class CreateTestApiRequest(
    val orderNo: Int,
    val isPublic: Boolean,
    val input: String,
    val expected: String,
)

@Serializable
private data class TaskApiResponse(
    val id: String,
    val name: String,
    val orderNo: Int,
    val description: String? = null,
    val timeLimitMs: Int,
    val memoryLimitMb: Int,
    val isArchived: Boolean,
    val allowedLanguages: List<Int> = listOf(0, 1, 2),
    val isSolved: Boolean = false,
)

@Serializable
private data class TestApiResponse(
    val id: String,
    val taskId: String,
    val orderNo: Int,
    val isPublic: Boolean,
    val input: String,
    val expected: String,
)

@Serializable
private data class TaskCreatedApiResponse(
    val id: String,
    val orderNo: Int,
    val name: String,
    val isArchived: Boolean,
)

@Serializable
private data class TestCreatedApiResponse(val taskId: String)

@Serializable
private data class UpdateTaskApiRequest(
    val name: String,
    val description: String,
    val orderNo: Int,
    val timeLimitMs: Int,
    val memoryLimitMb: Int,
    val allowedLanguages: List<Int>,
)

@Serializable
private data class TaskEditedApiResponse(val id: String)

@Serializable
private data class UpdateTestApiRequest(
    val orderNo: Int,
    val isPublic: Boolean,
    val input: String,
    val expected: String,
)

@Serializable
private data class TestEditedApiResponse(val taskId: String)

@Serializable
private data class CompetitionVersionChangedApiResponse(val version: Int)

@Serializable
private data class SetCompetitionStatusRequest(val status: Int)

@Serializable
private data class CreateSubmissionApiRequest(
    val mode: String,
    val language: String,
    val code: String,
)

@Serializable
private data class SubmissionListApiResponse(
    val id: String,
    val taskId: String,
    val userId: String? = null,
    val language: Int,
    val submittedAt: String,
    val status: Int,
    val verdict: Int? = null,
)

@Serializable
private data class SubmissionCreatedApiResponse(
    val id: String,
    val competitionId: String,
    val taskId: String,
    val status: Int,
    val submittedAt: String,
)

@Serializable
private data class SubmissionDetailsApiResponse(
    val id: String,
    val competitionId: String,
    val taskId: String,
    val userId: String? = null,
    val language: Int,
    val code: String,
    val submittedAt: String,
    val status: Int,
    val buildError: String? = null,
    val verdict: Int? = null,
)

@Serializable
private data class SubmissionRunsApiResponse(
    val runs: List<SubmissionRunApiResponse> = emptyList(),
)

@Serializable
private data class SubmissionRunApiResponse(val verdict: Int)

@Serializable
private data class PublicCheckApiResponse(
    val completed: Boolean,
    val built: Boolean,
    val buildError: String? = null,
    val finalVerdict: Int? = null,
    val runs: List<PublicCheckRunApiResponse> = emptyList(),
    val error: String? = null,
)

@Serializable
private data class PublicCheckRunApiResponse(
    val testOrderNo: Int,
    val outcome: PublicCheckOutcomeApiResponse,
)

@Serializable
private data class PublicCheckOutcomeApiResponse(val verdict: Int)

internal class CompetitionRepository(
    private val client: HttpClient,
    private val auth: AuthRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun join(code: String): CompetitionSummary {
        checkedResponse("/competitions/${code.encodeURLPathPart()}/join", HttpMethod.Post)
        return competition(code)
    }

    suspend fun myCompetitions(scope: String): List<CompetitionSummary> =
        request("/me/competitions?scope=${scope.encodeURLQueryComponent()}")

    suspend fun create(draft: CreateCompetitionRequest): CompetitionSummary =
        request(
            "/competitions",
            json.encodeToString(
                CreateCompetitionApiRequest(
                    name = draft.name,
                    description = draft.description,
                    endTime = draft.deadline,
                )
            ),
        )

    suspend fun createTask(id: String, task: CreateTaskRequest): TaskSummary {
        val created =
            request<TaskCreatedApiResponse>(
                path(id),
                json.encodeToString(
                    CreateTaskApiRequest(
                        name = task.name,
                        orderNo = task.orderNo,
                        description = task.statementMarkdown,
                        timeLimitMs = task.timeLimitMs,
                        memoryLimitMb = task.memoryLimitMb,
                        allowedLanguages = task.allowedLanguages,
                    )
                ),
            )

        var taskId = created.id
        for (test in task.tests) {
            val response =
                request<TestCreatedApiResponse>(
                    "/tasks/${taskId.encodeURLPathPart()}/tests",
                    json.encodeToString(
                        CreateTestApiRequest(
                            orderNo = test.orderNo,
                            isPublic = test.isPublic,
                            input = test.inputText,
                            expected = test.expectedOutputText,
                        )
                    ),
                )
            taskId = response.taskId
        }

        return TaskSummary(
            id = taskId,
            name = created.name,
            status = taskStatus(created.isArchived),
            orderNo = created.orderNo,
            allowedLanguages = task.allowedLanguages,
            publicTestsCount = task.tests.count(CreateTestRequest::isPublic),
        )
    }

    suspend fun publish(id: String) {
        checkedResponse(
            "/competitions/${id.encodeURLPathPart()}/status",
            HttpMethod.Patch,
            json.encodeToString(SetCompetitionStatusRequest(status = 1)),
        )
    }

    suspend fun deleteTask(taskId: String) {
        checkedResponse("/tasks/${taskId.encodeURLPathPart()}", HttpMethod.Delete)
    }

    suspend fun competition(id: String): CompetitionSummary =
        request("/competitions/${id.encodeURLPathPart()}")

    suspend fun tasks(id: String): List<TaskSummary> =
        request<List<TaskApiResponse>>(path(id)).map(TaskApiResponse::toSummary)

    suspend fun taskForEdit(taskId: String): CreateTaskRequest {
        val task = request<TaskApiResponse>("/tasks/${taskId.encodeURLPathPart()}")
        val tests = loadTaskTests(taskId)
        return CreateTaskRequest(
            name = task.name,
            orderNo = task.orderNo,
            statementMarkdown = task.description.orEmpty(),
            timeLimitMs = task.timeLimitMs,
            memoryLimitMb = task.memoryLimitMb,
            allowedLanguages = task.allowedLanguages,
            tests = tests.map { CreateTestRequest(it.orderNo, it.isPublic, it.input, it.expected) },
        )
    }

    suspend fun updateTask(competitionId: String, taskId: String, draft: CreateTaskRequest) {
        val originalTask = request<TaskApiResponse>("/tasks/${taskId.encodeURLPathPart()}")
        val taskChanged =
            originalTask.name != draft.name ||
                originalTask.description.orEmpty() != draft.statementMarkdown ||
                originalTask.timeLimitMs != draft.timeLimitMs ||
                originalTask.memoryLimitMb != draft.memoryLimitMb ||
                originalTask.allowedLanguages != draft.allowedLanguages

        var currentTaskId = originalTask.id
        if (taskChanged) {
            currentTaskId =
                request<TaskEditedApiResponse>(
                    "/tasks/${currentTaskId.encodeURLPathPart()}",
                    json.encodeToString(
                        UpdateTaskApiRequest(
                            name = draft.name,
                            description = draft.statementMarkdown,
                            orderNo = originalTask.orderNo,
                            timeLimitMs = draft.timeLimitMs,
                            memoryLimitMb = draft.memoryLimitMb,
                            allowedLanguages = draft.allowedLanguages,
                        )
                    ),
                    HttpMethod.Patch,
                ).id
        }

        val desiredTests =
            draft.tests.sortedBy(CreateTestRequest::orderNo).mapIndexed { index, test ->
                test.copy(orderNo = index + 1)
            }
        var currentTests = loadTaskTests(currentTaskId)
        for (test in desiredTests) {
            val existing = currentTests.singleOrNull { it.orderNo == test.orderNo }
            if (existing == null) {
                currentTaskId =
                    request<TestCreatedApiResponse>(
                        "/tasks/${currentTaskId.encodeURLPathPart()}/tests",
                        json.encodeToString(test.toApiRequest()),
                    ).taskId
                currentTests = loadTaskTests(currentTaskId)
            } else if (
                existing.isPublic != test.isPublic ||
                    existing.input != test.inputText ||
                    existing.expected != test.expectedOutputText
            ) {
                currentTaskId =
                    request<TestEditedApiResponse>(
                        "/tests/${existing.id.encodeURLPathPart()}",
                        json.encodeToString(
                            UpdateTestApiRequest(
                                orderNo = test.orderNo,
                                isPublic = test.isPublic,
                                input = test.inputText,
                                expected = test.expectedOutputText,
                            )
                        ),
                        HttpMethod.Patch,
                    ).taskId
                currentTests = loadTaskTests(currentTaskId)
            }
        }

        while (true) {
            val extraTest = currentTests.maxByOrNull(TestApiResponse::orderNo)
                ?.takeIf { it.orderNo > desiredTests.size }
                ?: break
            request<CompetitionVersionChangedApiResponse>(
                "/tests/${extraTest.id.encodeURLPathPart()}",
                method = HttpMethod.Delete,
            )
            currentTaskId =
                request<List<TaskApiResponse>>(path(competitionId))
                    .singleOrNull { it.orderNo == originalTask.orderNo }
                    ?.id
                    ?: error("Не удалось обновить задачу после удаления теста")
            currentTests = loadTaskTests(currentTaskId)
        }
    }

    suspend fun task(taskId: String): TaskDetails {
        val task = request<TaskApiResponse>("/tasks/${taskId.encodeURLPathPart()}")
        val tests = loadTaskTests(taskId)
        return TaskDetails(
            name = task.name,
            statementMarkdown = task.description.orEmpty(),
            timeLimitMs = task.timeLimitMs,
            memoryLimitMb = task.memoryLimitMb,
            allowedLanguages = task.allowedLanguages,
            publicTests =
                tests.filter(TestApiResponse::isPublic).map {
                    PublicExample(inputText = it.input, expectedOutputText = it.expected)
                },
        )
    }

    suspend fun submit(taskId: String, language: Int, code: String): Submission {
        val response =
            request<SubmissionCreatedApiResponse>(
                "/tasks/${taskId.encodeURLPathPart()}/submissions",
                json.encodeToString(
                    CreateSubmissionApiRequest(
                        mode = "FullSubmission",
                        language = language.toBackendLanguage(),
                        code = code,
                    )
                ),
            )
        return Submission(
            id = response.id,
            status = response.status,
            language = language,
            submittedAt = response.submittedAt,
            code = code,
            competitionId = response.competitionId,
            taskId = response.taskId,
        )
    }

    suspend fun submission(submissionId: String): Submission {
        val response =
            request<SubmissionDetailsApiResponse>(
                "/submissions/${submissionId.encodeURLPathPart()}"
            )
        val runs =
            request<SubmissionRunsApiResponse>(
                "/submissions/${submissionId.encodeURLPathPart()}/runs"
            )
        return response.toSubmission(runs.runs.map { SubmissionTestResult(it.verdict) })
    }

    suspend fun leaderboard(id: String): CompetitionLeaderboard {
        val leaderboard = request<CompetitionLeaderboard>(
            "/competitions/${id.encodeURLPathPart()}/leaderboard"
        )
        val namesByUserId = loadDisplayNames(leaderboard.participants.map(LeaderboardParticipant::userId))

        return leaderboard.copy(
            participants = leaderboard.participants.map { participant ->
                participant.copy(displayName = namesByUserId[participant.userId] ?: participant.userId)
            }
        )
    }

    suspend fun mySubmissions(page: Int, taskId: String? = null): List<Submission> {
        val taskFilter = taskId?.let { "&taskId=${it.encodeURLQueryComponent()}" }.orEmpty()
        return request("/me/submissions?page=$page$taskFilter")
    }

    suspend fun latestTaskSolution(taskId: String): Submission? {
        val latest = mySubmissions(page = 1, taskId = taskId).firstOrNull() ?: return null
        return request<SubmissionDetailsApiResponse>(
                "/submissions/${latest.id.encodeURLPathPart()}"
            )
            .toSubmission()
    }

    suspend fun myTaskSubmissions(
        taskId: String,
        page: Int,
        includeSubmitterNames: Boolean = false,
    ): List<Submission> {
        if (page > 1) return emptyList()
        val submissions = request<List<SubmissionListApiResponse>>(
            "/tasks/${taskId.encodeURLPathPart()}/submissions"
        ).map(SubmissionListApiResponse::toSubmission)
        if (!includeSubmitterNames) return submissions

        val namesByUserId = loadDisplayNames(submissions.mapNotNull(Submission::userId))
        return submissions.map { submission ->
            submission.copy(
                displayName = submission.userId?.let(namesByUserId::get) ?: submission.userId
            )
        }
    }

    suspend fun testPublic(taskId: String, language: Int, code: String): Submission {
        val response =
            request<PublicCheckApiResponse>(
                "/tasks/${taskId.encodeURLPathPart()}/submissions",
                json.encodeToString(
                    CreateSubmissionApiRequest(
                        mode = "PublicCheck",
                        language = language.toBackendLanguage(),
                        code = code,
                    )
                ),
            )
        if (!response.completed) {
            error(response.error ?: "Не удалось завершить проверку публичных тестов")
        }

        return Submission(
            id = "public-check",
            status = 1,
            verdict = response.finalVerdict ?: if (!response.built) 6 else null,
            compilerOutput = response.buildError,
            testResults = response.runs.map {
                SubmissionTestResult(it.outcome.verdict, it.testOrderNo)
            },
        )
    }

    private suspend fun loadDisplayNames(userIds: Iterable<String>): Map<String, String> {
        val namesByUserId = mutableMapOf<String, String>()
        for (batch in userIds.distinct().chunked(100)) {
            auth.profilesByIds(batch).forEach { profile ->
                profile.displayName()
                    .takeIf(String::isNotBlank)
                    ?.let { namesByUserId[profile.id] = it }
            }
        }
        return namesByUserId
    }

    private fun path(id: String) = "/competitions/${id.encodeURLPathPart()}/tasks"

    private suspend fun loadTaskTests(taskId: String): List<TestApiResponse> =
        request("/tasks/${taskId.encodeURLPathPart()}/tests")

    private suspend inline fun <reified T> request(
        path: String,
        body: String? = null,
        method: HttpMethod = if (body == null) HttpMethod.Get else HttpMethod.Post,
    ): T =
        json.decodeFromString(checkedResponse(path, method, body))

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
                    ?: text.takeIf(String::isNotBlank)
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

private fun TaskApiResponse.toSummary() =
    TaskSummary(
        id = id,
        name = name,
        status = if (isSolved && !isArchived) "Зачтено" else taskStatus(isArchived),
        orderNo = orderNo,
        isArchived = isArchived,
        isSolved = isSolved,
        allowedLanguages = allowedLanguages,
    )

private fun taskStatus(isArchived: Boolean) = if (isArchived) "В архиве" else "Доступна"

private fun CreateTestRequest.toApiRequest() =
    CreateTestApiRequest(orderNo, isPublic, inputText, expectedOutputText)

private fun SubmissionListApiResponse.toSubmission() =
    Submission(
        id = id,
        status = status,
        verdict = verdict,
        userId = userId,
        language = language,
        submittedAt = submittedAt,
        taskId = taskId,
    )

private fun SubmissionDetailsApiResponse.toSubmission(
    testResults: List<SubmissionTestResult> = emptyList(),
) =
    Submission(
        id = id,
        status = status,
        verdict = verdict,
        userId = userId,
        compilerOutput = buildError,
        testResults = testResults,
        language = language,
        submittedAt = submittedAt,
        code = code,
        competitionId = competitionId,
        taskId = taskId,
    )

private fun Int.toBackendLanguage(): String =
    when (this) {
        0 -> "Cpp"
        1 -> "CSharp"
        2 -> "Java"
        3 -> "Python"
        else -> error("Этот язык программирования не поддерживается backend")
    }
