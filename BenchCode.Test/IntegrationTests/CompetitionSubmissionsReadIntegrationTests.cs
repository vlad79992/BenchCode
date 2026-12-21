extern alias CompetitionService;
using BenchCode.Shared;
using SharedVerdict = BenchCode.Shared.Entities.Verdict;
using Competition = CompetitionService::BenchCode.CompetitionService.Entities.Competition;
using CompetitionStatus = CompetitionService::BenchCode.CompetitionService.Entities.CompetitionStatus;
using ContestPermission = CompetitionService::BenchCode.CompetitionService.Entities.ContestPermission;
using CompetitionTask = CompetitionService::BenchCode.CompetitionService.Entities.Task;
using CompetitionTest = CompetitionService::BenchCode.CompetitionService.Entities.Test;
using Submission = CompetitionService::BenchCode.CompetitionService.Entities.Submission;
using SubmissionStatus = CompetitionService::BenchCode.CompetitionService.Entities.SubmissionStatus;
using Language = CompetitionService::BenchCode.CompetitionService.Entities.Language;
using Run = CompetitionService::BenchCode.CompetitionService.Entities.Run;
using Participation = CompetitionService::BenchCode.CompetitionService.Entities.Participation;
using CompetitionVersion = CompetitionService::BenchCode.CompetitionService.Entities.CompetitionVersion;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.DependencyInjection;
using System.Net;
using System.Text.Json;
using CompetitionDbContext = CompetitionService::BenchCode.CompetitionService.CompetitionDbContext;

namespace BenchCode.Test.IntegrationTests;

[Collection("AuthTests")]
public sealed class CompetitionSubmissionsReadIntegrationTests(Fixture fixture)
{
    [Fact]
    public async Task MySubmissions_ReturnsOnlyOwnSubmissionsAndFiltersByTask()
    {
        var userId = Guid.NewGuid().ToString();
        var competitionId = Competition.GenerateId();
        var version = new CompetitionVersion
        {
            CompetitionId = competitionId,
            VersionNumber = 1,
            Name = "My submissions"
        };
        var firstTask = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 1,
            Name = "First"
        };
        var secondTask = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 2,
            Name = "Second"
        };
        var earlier = CreateAcceptedSubmission(competitionId, firstTask.Id, userId);
        earlier.SubmittedAt = DateTimeOffset.UtcNow.AddMinutes(-1);
        var latest = CreateAcceptedSubmission(competitionId, secondTask.Id, userId);
        var otherUser = CreateAcceptedSubmission(competitionId, firstTask.Id, "other-user");

        await using (var scope = fixture.CompetitionFactory.Services.CreateAsyncScope())
        {
            var db = scope.ServiceProvider.GetRequiredService<CompetitionDbContext>();
            db.Competitions.Add(new Competition
            {
                Id = competitionId,
                CreatorId = userId,
                Status = CompetitionStatus.Published,
                Version = 1
            });
            db.CompetitionVersions.Add(version);
            db.Tasks.AddRange(firstTask, secondTask);
            db.Submissions.AddRange(earlier, latest, otherUser);
            await db.SaveChangesAsync();
        }

        using var client = CreateClient(userId);
        using var all = JsonDocument.Parse(await client.GetStringAsync("/internal/me/submissions"));
        var rows = all.RootElement.EnumerateArray().ToArray();
        Assert.Equal(new[] { latest.Id, earlier.Id }, rows.Select(row => row.GetProperty("id").GetGuid()));
        Assert.Equal("Second", rows[0].GetProperty("taskName").GetString());
        Assert.Equal("My submissions", rows[0].GetProperty("competitionName").GetString());

        using var filtered = JsonDocument.Parse(await client.GetStringAsync(
            $"/internal/me/submissions?taskId={firstTask.Id}"));
        var row = Assert.Single(filtered.RootElement.EnumerateArray());
        Assert.Equal(earlier.Id, row.GetProperty("id").GetGuid());
    }

    [Fact]
    public async Task Leaderboard_ReturnsAllFinishedSubmissionsAndHidesHiddenParticipants()
    {
        var competitionId = Competition.GenerateId();
        var version = new CompetitionVersion
        {
            CompetitionId = competitionId,
            VersionNumber = 1,
            Name = "Leaderboard",
            EndTime = DateTimeOffset.UtcNow.AddHours(1)
        };
        var firstTask = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 1,
            Name = "First"
        };
        var secondTask = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 2,
            Name = "Second"
        };
        var firstTest = new CompetitionTest { TaskId = firstTask.Id, OrderNo = 1 };
        var secondTest = new CompetitionTest { TaskId = secondTask.Id, OrderNo = 1 };
        var aliceFirst = CreateAcceptedSubmission(competitionId, firstTask.Id, "alice");
        var aliceFirstRetry = CreateAcceptedSubmission(competitionId, firstTask.Id, "alice");
        var aliceSecond = CreateAcceptedSubmission(competitionId, secondTask.Id, "alice");
        var bobFirst = CreateAcceptedSubmission(competitionId, firstTask.Id, "bob");
        var bobWrong = CreateAcceptedSubmission(competitionId, firstTask.Id, "bob");
        bobWrong.Verdict = SharedVerdict.WA;
        var hiddenSubmission = CreateAcceptedSubmission(competitionId, firstTask.Id, "hidden");
        var lateSubmission = CreateAcceptedSubmission(competitionId, secondTask.Id, "bob");
        lateSubmission.SubmittedAt = DateTimeOffset.UtcNow.AddHours(2);

        await using (var scope = fixture.CompetitionFactory.Services.CreateAsyncScope())
        {
            var db = scope.ServiceProvider.GetRequiredService<CompetitionDbContext>();
            db.Competitions.Add(new Competition
            {
                Id = competitionId,
                CreatorId = "owner",
                Status = CompetitionStatus.Published,
                Version = 1
            });
            db.CompetitionVersions.Add(version);
            db.Tasks.AddRange(firstTask, secondTask);
            db.Tests.AddRange(firstTest, secondTest);
            db.Submissions.AddRange(
                aliceFirst,
                aliceFirstRetry,
                aliceSecond,
                bobFirst,
                bobWrong,
                hiddenSubmission,
                lateSubmission);
            db.Runs.AddRange(
                CreateRun(aliceFirst, firstTest, 100, 500),
                CreateRun(aliceFirstRetry, firstTest, 150, 450),
                CreateRun(aliceSecond, secondTest, 200, 300),
                CreateRun(bobFirst, firstTest, 200, 100),
                CreateRun(bobWrong, firstTest, 300, 150, SharedVerdict.WA),
                CreateRun(hiddenSubmission, firstTest, 1, 1),
                CreateRun(lateSubmission, secondTest, 1, 1));
            db.Participations.AddRange(
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "owner",
                    Permission = ContestPermission.Owner
                },
                new Participation { CompetitionId = competitionId, UserId = "alice" },
                new Participation { CompetitionId = competitionId, UserId = "bob" },
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "hidden",
                    IsHidden = true
                });
            await db.SaveChangesAsync();
        }

        using var participant = CreateClient("alice");
        using var response = await participant.GetAsync(
            $"/internal/competitions/{competitionId}/leaderboard");
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        using var body = JsonDocument.Parse(await response.Content.ReadAsStringAsync());
        Assert.All(body.RootElement.GetProperty("tasks").EnumerateArray(), task =>
            Assert.Equal(1, task.GetProperty("totalTests").GetInt32()));
        var rows = body.RootElement.GetProperty("participants").EnumerateArray().ToArray();
        Assert.Equal(3, rows.Length);
        Assert.DoesNotContain(rows, row => row.GetProperty("userId").GetString() == "hidden");

        var alice = Assert.Single(rows, row => row.GetProperty("userId").GetString() == "alice");
        Assert.False(alice.TryGetProperty("place", out _));
        var aliceSubmissions = alice.GetProperty("submissions").EnumerateArray().ToArray();
        Assert.Equal(3, aliceSubmissions.Length);
        Assert.Equal(2, aliceSubmissions.Count(item =>
            item.GetProperty("taskId").GetGuid() == firstTask.Id));
        var firstAliceSolution = Assert.Single(aliceSubmissions, item =>
            item.GetProperty("submissionId").GetGuid() == aliceFirst.Id);
        Assert.Equal(100d, firstAliceSolution.GetProperty("timeMilliseconds").GetDouble());
        Assert.Equal(500L, firstAliceSolution.GetProperty("memoryBytes").GetInt64());
        Assert.Equal(1, firstAliceSolution.GetProperty("passedTests").GetInt32());
        Assert.False(firstAliceSolution.TryGetProperty("runs", out _));
        Assert.False(firstAliceSolution.TryGetProperty("code", out _));

        var bob = Assert.Single(rows, row => row.GetProperty("userId").GetString() == "bob");
        var bobSubmissions = bob.GetProperty("submissions").EnumerateArray().ToArray();
        Assert.Equal(2, bobSubmissions.Length);
        var wrong = Assert.Single(bobSubmissions, item =>
            item.GetProperty("verdict").GetInt32() == (int)SharedVerdict.WA);
        Assert.Equal(0, wrong.GetProperty("passedTests").GetInt32());
        Assert.DoesNotContain(bobSubmissions, item =>
            item.GetProperty("taskId").GetGuid() == secondTask.Id);
    }

    [Fact]
    public async Task SubmissionReads_RespectCodeAndHiddenTestVisibility()
    {
        var competitionId = Competition.GenerateId();
        var version = new CompetitionVersion
        {
            CompetitionId = competitionId,
            VersionNumber = 1,
            Name = "Competition",
            AllowViewOthersCode = true
        };
        var task = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 1,
            Name = "Task"
        };
        var publicTest = new CompetitionTest
        {
            TaskId = task.Id,
            OrderNo = 1,
            IsPublic = true,
            Input = "public input",
            Expected = "public expected"
        };
        var hiddenTest = new CompetitionTest
        {
            TaskId = task.Id,
            OrderNo = 2,
            IsPublic = false,
            Input = "hidden input",
            Expected = "hidden expected"
        };
        var submission = new Submission
        {
            CompetitionId = competitionId,
            TaskId = task.Id,
            UserId = "submitter",
            Language = Language.CSharp,
            Code = "public class Program {}",
            CompetitionVersion = 1,
            Status = SubmissionStatus.Finished,
            Verdict = SharedVerdict.WA
        };
        var hiddenAuthorSubmission = new Submission
        {
            CompetitionId = competitionId,
            TaskId = task.Id,
            UserId = "hidden-author",
            Language = Language.Python,
            Code = "print('secret')",
            CompetitionVersion = 1,
            Status = SubmissionStatus.Finished,
            Verdict = SharedVerdict.OK
        };
        var publicRun = new Run
        {
            SubmissionId = submission.Id,
            TestId = publicTest.Id,
            Verdict = SharedVerdict.OK,
            Stdout = "public stdout",
            Stderr = "public stderr",
            ExitCode = 0,
            Time = TimeSpan.FromMilliseconds(4)
        };
        var hiddenRun = new Run
        {
            SubmissionId = submission.Id,
            TestId = hiddenTest.Id,
            Verdict = SharedVerdict.WA,
            Stdout = "hidden stdout",
            Stderr = "hidden stderr",
            ExitCode = 1,
            Time = TimeSpan.FromMilliseconds(8)
        };

        await using (var scope = fixture.CompetitionFactory.Services.CreateAsyncScope())
        {
            var db = scope.ServiceProvider.GetRequiredService<CompetitionDbContext>();
            db.Competitions.Add(new Competition
            {
                Id = competitionId,
                CreatorId = "owner",
                Status = CompetitionStatus.Published,
                Version = 1
            });
            db.CompetitionVersions.Add(version);
            db.Tasks.Add(task);
            db.Tests.AddRange(publicTest, hiddenTest);
            db.Submissions.AddRange(submission, hiddenAuthorSubmission);
            db.Runs.AddRange(publicRun, hiddenRun);
            db.Participations.AddRange(
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "owner",
                    Permission = ContestPermission.Owner
                },
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "submitter"
                },
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "viewer"
                },
                new Participation
                {
                    CompetitionId = competitionId,
                    UserId = "hidden-author",
                    IsHidden = true
                });
            await db.SaveChangesAsync();
        }

        using var viewer = CreateClient("viewer");
        using var listResponse = await viewer.GetAsync($"/internal/tasks/{task.Id}/submissions");
        Assert.Equal(HttpStatusCode.OK, listResponse.StatusCode);
        using var listBody = JsonDocument.Parse(await listResponse.Content.ReadAsStringAsync());
        Assert.Single(listBody.RootElement.EnumerateArray());
        Assert.Equal(
            submission.Id.ToString(),
            listBody.RootElement[0].GetProperty("id").GetString());

        using var visibleSubmissionResponse = await viewer.GetAsync($"/internal/submissions/{submission.Id}");
        Assert.Equal(HttpStatusCode.OK, visibleSubmissionResponse.StatusCode);
        using var visibleSubmissionBody = JsonDocument.Parse(
            await visibleSubmissionResponse.Content.ReadAsStringAsync());
        Assert.Equal("public class Program {}", visibleSubmissionBody.RootElement.GetProperty("code").GetString());

        using var hiddenSubmissionResponse = await viewer.GetAsync(
            $"/internal/submissions/{hiddenAuthorSubmission.Id}");
        Assert.Equal(HttpStatusCode.NotFound, hiddenSubmissionResponse.StatusCode);

        using var viewerRunsResponse = await viewer.GetAsync(
            $"/internal/submissions/{submission.Id}/runs");
        Assert.Equal(HttpStatusCode.OK, viewerRunsResponse.StatusCode);
        using var viewerRunsBody = JsonDocument.Parse(
            await viewerRunsResponse.Content.ReadAsStringAsync());
        var viewerRuns = viewerRunsBody.RootElement.GetProperty("runs").EnumerateArray().ToArray();
        Assert.Single(viewerRuns);
        Assert.Equal(1, viewerRuns[0].GetProperty("testOrderNo").GetInt32());

        using var submitter = CreateClient("submitter");
        using var runsResponse = await submitter.GetAsync($"/internal/submissions/{submission.Id}/runs");
        Assert.Equal(HttpStatusCode.OK, runsResponse.StatusCode);
        using var runsBody = JsonDocument.Parse(await runsResponse.Content.ReadAsStringAsync());
        var hiddenRunSummary = runsBody.RootElement.GetProperty("runs")
            .EnumerateArray()
            .Single(item => item.GetProperty("testOrderNo").GetInt32() == 2);
        Assert.Equal((int)SharedVerdict.WA, hiddenRunSummary.GetProperty("verdict").GetInt32());
        Assert.False(hiddenRunSummary.TryGetProperty("runId", out _));
        Assert.False(hiddenRunSummary.TryGetProperty("time", out _));

        using var hiddenRunDetailsResponse = await submitter.GetAsync(
            $"/internal/submissions/{submission.Id}/runs/{hiddenRun.Id}");
        Assert.Equal(HttpStatusCode.NotFound, hiddenRunDetailsResponse.StatusCode);

        using var publicRunDetailsResponse = await viewer.GetAsync(
            $"/internal/submissions/{submission.Id}/runs/{publicRun.Id}");
        Assert.Equal(HttpStatusCode.OK, publicRunDetailsResponse.StatusCode);
        using var publicRunDetailsBody = JsonDocument.Parse(
            await publicRunDetailsResponse.Content.ReadAsStringAsync());
        Assert.Equal("public input", publicRunDetailsBody.RootElement.GetProperty("input").GetString());
        Assert.Equal("public expected", publicRunDetailsBody.RootElement.GetProperty("expected").GetString());
        Assert.Equal("public stdout", publicRunDetailsBody.RootElement.GetProperty("stdout").GetString());

        using var owner = CreateClient("owner");
        using var hiddenRunForOwner = await owner.GetAsync(
            $"/internal/submissions/{submission.Id}/runs/{hiddenRun.Id}");
        Assert.Equal(HttpStatusCode.OK, hiddenRunForOwner.StatusCode);
        using var hiddenRunForOwnerBody = JsonDocument.Parse(
            await hiddenRunForOwner.Content.ReadAsStringAsync());
        Assert.Equal("hidden input", hiddenRunForOwnerBody.RootElement.GetProperty("input").GetString());
        Assert.Equal("hidden expected", hiddenRunForOwnerBody.RootElement.GetProperty("expected").GetString());
        Assert.Equal("hidden stdout", hiddenRunForOwnerBody.RootElement.GetProperty("stdout").GetString());
    }

    [Fact]
    public async Task SubmissionReads_RestrictCodeWhenCompetitionDisallowsIt()
    {
        var competitionId = Competition.GenerateId();
        var version = new CompetitionVersion
        {
            CompetitionId = competitionId,
            VersionNumber = 1,
            Name = "Private code competition",
            AllowViewOthersCode = false
        };
        var task = new CompetitionTask
        {
            CompetitionVersionId = version.Id,
            OrderNo = 1,
            Name = "Task"
        };
        var writerSubmission = new Submission
        {
            CompetitionId = competitionId,
            TaskId = task.Id,
            UserId = "writer",
            Language = Language.Cpp,
            Code = "int main() {}",
            CompetitionVersion = 1
        };
        var viewerSubmission = new Submission
        {
            CompetitionId = competitionId,
            TaskId = task.Id,
            UserId = "viewer",
            Language = Language.Cpp,
            Code = "int main() { return 0; }",
            CompetitionVersion = 1
        };

        await using (var scope = fixture.CompetitionFactory.Services.CreateAsyncScope())
        {
            var db = scope.ServiceProvider.GetRequiredService<CompetitionDbContext>();
            db.Competitions.Add(new Competition
            {
                Id = competitionId,
                CreatorId = "owner",
                Status = CompetitionStatus.Published,
                Version = 1
            });
            db.CompetitionVersions.Add(version);
            db.Tasks.Add(task);
            db.Submissions.AddRange(writerSubmission, viewerSubmission);
            db.Participations.AddRange(
                new Participation { CompetitionId = competitionId, UserId = "writer" },
                new Participation { CompetitionId = competitionId, UserId = "viewer" });
            await db.SaveChangesAsync();
        }

        using var viewer = CreateClient("viewer");
        using var listResponse = await viewer.GetAsync($"/internal/tasks/{task.Id}/submissions");
        Assert.Equal(HttpStatusCode.OK, listResponse.StatusCode);
        using var listBody = JsonDocument.Parse(await listResponse.Content.ReadAsStringAsync());
        Assert.Single(listBody.RootElement.EnumerateArray());
        Assert.Equal(
            viewerSubmission.Id.ToString(),
            listBody.RootElement[0].GetProperty("id").GetString());

        using var otherSubmissionResponse = await viewer.GetAsync(
            $"/internal/submissions/{writerSubmission.Id}");
        Assert.Equal(HttpStatusCode.NotFound, otherSubmissionResponse.StatusCode);

        using var writer = CreateClient("writer");
        using var ownSubmissionResponse = await writer.GetAsync(
            $"/internal/submissions/{writerSubmission.Id}");
        Assert.Equal(HttpStatusCode.OK, ownSubmissionResponse.StatusCode);
    }

    private HttpClient CreateClient(string userId)
    {
        var client = fixture.CompetitionFactory.CreateClient(
            new WebApplicationFactoryClientOptions
            {
                BaseAddress = new Uri("https://localhost")
            });
        client.DefaultRequestHeaders.Add(InternalRequestHeaders.UserId, userId);
        return client;
    }

    private static Submission CreateAcceptedSubmission(
        string competitionId,
        Guid taskId,
        string userId) =>
        new()
        {
            CompetitionId = competitionId,
            TaskId = taskId,
            UserId = userId,
            Language = Language.CSharp,
            Code = "public class Program {}",
            CompetitionVersion = 1,
            Status = SubmissionStatus.Finished,
            Verdict = SharedVerdict.OK
        };

    private static Run CreateRun(
        Submission submission,
        CompetitionTest test,
        int timeMilliseconds,
        long memoryBytes,
        SharedVerdict verdict = SharedVerdict.OK) =>
        new()
        {
            SubmissionId = submission.Id,
            TestId = test.Id,
            Verdict = verdict,
            Time = TimeSpan.FromMilliseconds(timeMilliseconds),
            MemoryBytes = memoryBytes
        };
}
