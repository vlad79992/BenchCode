using BenchCode.CompetitionService.Entities;
using BenchCode.Shared;
using BenchCode.Shared.Entities;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using CompetitionSubmissionStatus = BenchCode.CompetitionService.Entities.SubmissionStatus;

namespace BenchCode.CompetitionService.Controllers.Competitions;

[ApiController]

[Route("internal/competitions")]
public sealed class CompetitionsReadController(CompetitionDbContext db) : ControllerBase
{
    private const double TimeWeight = 0.5d;
    private const double MemoryWeight = 0.5d;

    [HttpGet("{id}")]
    public async Task<ActionResult<CompetitionDetails>> GetById(
        [FromRoute] string id,
        [FromHeader(Name = InternalRequestHeaders.UserId)] string? userId,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(userId))
            return Unauthorized();

        var competition = await db.Competitions.AsNoTracking()
            .Where(item => item.Id == id)
            .Join(
                db.CompetitionVersions.AsNoTracking(),
                item => new { CompetitionId = item.Id, VersionNumber = item.Version },
                version => new { version.CompetitionId, version.VersionNumber },
                (item, version) => new CompetitionDetails(
                    item.Id,
                    version.Name,
                    version.Description,
                    item.CreatorId,
                    item.Status,
                    item.Version,
                    version.StartTime,
                    version.EndTime,
                    version.AllowViewOthersCode,
                    version.CreatedAt))
            .FirstOrDefaultAsync(cancellationToken);

        return competition is null ? NotFound() : Ok(competition);
    }

    [HttpGet("{id}/leaderboard")]
    public async Task<ActionResult<LeaderboardResponse>> GetLeaderboard(
        [FromRoute] string id,
        [FromHeader(Name = InternalRequestHeaders.UserId)] string? userId,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(userId))
            return Unauthorized();

        var competition = await db.Competitions.AsNoTracking()
            .Where(item => item.Id == id)
            .Select(item => new
            {
                item.CreatorId,
                item.Version,
                IsParticipant = item.Participations.Any(participation => participation.UserId == userId)
            })
            .SingleOrDefaultAsync(cancellationToken);
        if (competition is null)
            return NotFound();

        var isOwner = competition.CreatorId == userId;
        if (!isOwner && !competition.IsParticipant)
            return NotFound();

        var version = await db.CompetitionVersions.AsNoTracking()
            .Where(item => item.CompetitionId == id && item.VersionNumber == competition.Version)
            .Select(item => new { item.Id, item.VersionNumber, item.EndTime })
            .SingleOrDefaultAsync(cancellationToken);
        if (version is null)
            return NotFound();

        var participantQuery = db.Participations.AsNoTracking()
            .Where(item => item.CompetitionId == id);
        if (!isOwner)
        {
            participantQuery = participantQuery.Where(item => !item.IsHidden || item.UserId == userId);
        }

        var participants = await participantQuery
            .OrderBy(item => item.UserId)
            .Select(item => item.UserId)
            .ToListAsync(cancellationToken);

        var tasks = await db.Tasks.AsNoTracking()
            .Where(item => item.CompetitionVersionId == version.Id && !item.IsArchived)
            .OrderBy(item => item.OrderNo)
            .Select(item => new LeaderboardTask(item.Id, item.OrderNo, item.Name, item.Tests.Count))
            .ToListAsync(cancellationToken);

        var taskIds = tasks.Select(task => task.TaskId).ToArray();
        var submissionsQuery = db.Submissions.AsNoTracking()
            .Where(item =>
                item.CompetitionId == id &&
                item.CompetitionVersion == version.VersionNumber &&
                item.Status == CompetitionSubmissionStatus.Finished &&
                item.Verdict == Verdict.OK &&
                !item.IsLate &&
                taskIds.Contains(item.TaskId));
        if (version.EndTime is not null)
            submissionsQuery = submissionsQuery.Where(item => item.SubmittedAt <= version.EndTime.Value);

        var submissions = await submissionsQuery
            .Include(item => item.Runs)
            .ToListAsync(cancellationToken);

        var visibleParticipantIds = participants.ToHashSet(StringComparer.Ordinal);
        var taskById = tasks.ToDictionary(task => task.TaskId);
        var attempts = submissions
            .Where(submission =>
                visibleParticipantIds.Contains(submission.UserId) &&
                taskById.TryGetValue(submission.TaskId, out var task) &&
                task.TestCount > 0 &&
                submission.Runs.Count == task.TestCount)
            .Select(submission => new LeaderboardAttempt(
                submission.UserId,
                submission.TaskId,
                submission.Runs.Max(run => run.Time),
                submission.Runs.Max(run => run.MemoryBytes)))
            .ToArray();

        var selectedAttempts = new List<ScoredAttempt>();
        foreach (var task in tasks)
        {
            var taskAttempts = attempts.Where(attempt => attempt.TaskId == task.TaskId).ToArray();
            if (taskAttempts.Length == 0)
                continue;

            var bestTimeMilliseconds = Math.Max(
                taskAttempts.Min(attempt => attempt.Time.TotalMilliseconds),
                1d);
            var bestMemoryBytes = Math.Max(taskAttempts.Min(attempt => attempt.MemoryBytes), 1L);
            var scored = taskAttempts
                .Select(attempt => new ScoredAttempt(
                    attempt,
                    TimeWeight * attempt.Time.TotalMilliseconds / bestTimeMilliseconds +
                    MemoryWeight * attempt.MemoryBytes / bestMemoryBytes))
                .GroupBy(item => item.Attempt.UserId, StringComparer.Ordinal)
                .Select(group => group
                    .OrderBy(item => item.Score)
                    .ThenBy(item => item.Attempt.Time)
                    .ThenBy(item => item.Attempt.MemoryBytes)
                    .First());
            selectedAttempts.AddRange(scored);
        }

        var attemptsByUser = selectedAttempts
            .GroupBy(item => item.Attempt.UserId, StringComparer.Ordinal)
            .ToDictionary(group => group.Key, group => group.ToArray(), StringComparer.Ordinal);
        var taskStats = tasks.Select(task =>
        {
            var taskResults = selectedAttempts
                .Where(item => item.Attempt.TaskId == task.TaskId)
                .ToArray();
            return new LeaderboardTaskStatistics(
                task.TaskId,
                task.OrderNo,
                task.Name,
                taskResults.Length,
                taskResults.Length == 0 ? null : taskResults.Average(item => item.Attempt.Time.TotalMilliseconds),
                taskResults.Length == 0 ? null : taskResults.Average(item => (double)item.Attempt.MemoryBytes));
        }).ToArray();

        var rows = participants
            .Select(participantId =>
            {
                var userAttempts = attemptsByUser.GetValueOrDefault(participantId, []);
                var results = tasks.Select(task =>
                {
                    var attempt = userAttempts.FirstOrDefault(item => item.Attempt.TaskId == task.TaskId);
                    return new LeaderboardTaskResult(
                        task.TaskId,
                        task.OrderNo,
                        task.Name,
                        attempt is not null,
                        attempt?.Attempt.Time.TotalMilliseconds,
                        attempt?.Attempt.MemoryBytes,
                        attempt?.Score);
                }).ToArray();

                return new LeaderboardParticipant(
                    0,
                    participantId,
                    userAttempts.Length,
                    userAttempts.Sum(item => item.Attempt.Time.TotalMilliseconds),
                    userAttempts.Sum(item => item.Attempt.MemoryBytes),
                    Math.Round(userAttempts.Sum(item => item.Score), 6, MidpointRounding.AwayFromZero),
                    results);
            })
            .OrderByDescending(item => item.SolvedTasks)
            .ThenBy(item => item.Score)
            .ThenBy(item => item.UserId, StringComparer.Ordinal)
            .ToArray();

        var rankedRows = new LeaderboardParticipant[rows.Length];
        for (var index = 0; index < rows.Length; index++)
        {
            var place = index > 0 &&
                        rows[index].SolvedTasks == rows[index - 1].SolvedTasks &&
                        rows[index].Score == rows[index - 1].Score
                ? rankedRows[index - 1].Place
                : index + 1;
            rankedRows[index] = rows[index] with { Place = place };
        }

        var selectedCount = selectedAttempts.Count;
        return Ok(new LeaderboardResponse(
            id,
            version.VersionNumber,
            selectedCount > 0,
            TimeWeight,
            MemoryWeight,
            rankedRows,
            taskStats,
            new LeaderboardStatistics(
                participants.Count,
                participants.Count == 0 ? 0 : (double)selectedCount / participants.Count,
                selectedCount == 0 ? null : selectedAttempts.Average(item => item.Attempt.Time.TotalMilliseconds),
                selectedCount == 0 ? null : selectedAttempts.Average(item => (double)item.Attempt.MemoryBytes))));
    }

    [HttpGet("{id}/versions")]
    public async Task<ActionResult<IReadOnlyList<CompetitionVersionListItem>>> GetVersions(
        [FromRoute] string id,
        [FromHeader(Name = InternalRequestHeaders.UserId)] string? userId,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(userId))
            return Unauthorized();

        var isOwner = await db.Competitions.AsNoTracking()
            .AnyAsync(competition => competition.Id == id && competition.CreatorId == userId,
                      cancellationToken);
        if (!isOwner)
            return NotFound();

        var versions = await db.CompetitionVersions.AsNoTracking()
            .Where(version => version.CompetitionId == id)
            .OrderByDescending(version => version.VersionNumber)
            .Select(version => new CompetitionVersionListItem(
                version.VersionNumber,
                version.CreatedAt))
            .ToListAsync(cancellationToken);

        return Ok(versions);
    }

    [HttpGet("{id}/versions/{versionNumber:int}")]
    public async Task<ActionResult<CompetitionVersionDetails>> GetVersionByNumber(
        [FromRoute] string id,
        [FromRoute] int versionNumber,
        [FromHeader(Name = InternalRequestHeaders.UserId)] string? userId,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(userId))
            return Unauthorized();

        var version = await db.CompetitionVersions.AsNoTracking()
            .AsSplitQuery()
            .Include(item => item.Tasks)
            .ThenInclude(task => task.Tests)
            .FirstOrDefaultAsync(item =>
                item.CompetitionId == id &&
                item.VersionNumber == versionNumber &&
                item.Competition != null &&
                item.Competition.CreatorId == userId,
                cancellationToken);
        if (version is null)
            return NotFound();

        var result = new CompetitionVersionDetails(
            version.CompetitionId,
            version.VersionNumber,
            version.Name,
            version.Description,
            version.StartTime,
            version.EndTime,
            version.AllowViewOthersCode,
            version.CreatedAt,
            version.Tasks
                .OrderBy(task => task.OrderNo)
                .Select(task => new CompetitionTaskVersionDetails(
                    task.Id,
                    task.OrderNo,
                    task.Name,
                    task.Description,
                    task.TimeLimitMs,
                    task.MemoryLimitMb,
                    task.IsArchived,
                    task.Tests
                        .OrderBy(test => test.OrderNo)
                        .Select(test => new CompetitionTestVersionDetails(
                            test.Id,
                            test.OrderNo,
                            test.IsPublic,
                            test.Input,
                            test.Expected))
                        .ToArray()))
                .ToArray());

        return Ok(result);
    }

    public sealed record CompetitionDetails(
        string Id,
        string Name,
        string? Description,
        string CreatorId,
        CompetitionStatus Status,
        int Version,
        DateTimeOffset? StartTime,
        DateTimeOffset? EndTime,
        bool AllowViewOthersCode,
        DateTimeOffset VersionCreatedAt);

    public sealed record CompetitionVersionListItem(
        int Version,
        DateTimeOffset CreatedAt);

    public sealed record CompetitionVersionDetails(
        string CompetitionId,
        int Version,
        string Name,
        string? Description,
        DateTimeOffset? StartTime,
        DateTimeOffset? EndTime,
        bool AllowViewOthersCode,
        DateTimeOffset CreatedAt,
        IReadOnlyList<CompetitionTaskVersionDetails> Tasks);

    public sealed record CompetitionTaskVersionDetails(
        Guid Id,
        int OrderNo,
        string Name,
        string? Description,
        int TimeLimitMs,
        int MemoryLimitMb,
        bool IsArchived,
        IReadOnlyList<CompetitionTestVersionDetails> Tests);

    public sealed record CompetitionTestVersionDetails(
        Guid Id,
        int OrderNo,
        bool IsPublic,
        string Input,
        string Expected);

    public sealed record LeaderboardResponse(
        string CompetitionId,
        int Version,
        bool HasSuccessfulSubmissions,
        double TimeWeight,
        double MemoryWeight,
        IReadOnlyList<LeaderboardParticipant> Participants,
        IReadOnlyList<LeaderboardTaskStatistics> Tasks,
        LeaderboardStatistics Statistics);

    public sealed record LeaderboardParticipant(
        int Place,
        string UserId,
        int SolvedTasks,
        double TotalTimeMilliseconds,
        long TotalMemoryBytes,
        double Score,
        IReadOnlyList<LeaderboardTaskResult> Tasks);

    public sealed record LeaderboardTaskResult(
        Guid TaskId,
        int OrderNo,
        string Name,
        bool Solved,
        double? TimeMilliseconds,
        long? MemoryBytes,
        double? Score);

    public sealed record LeaderboardTaskStatistics(
        Guid TaskId,
        int OrderNo,
        string Name,
        int SolvedParticipants,
        double? AverageTimeMilliseconds,
        double? AverageMemoryBytes);

    public sealed record LeaderboardStatistics(
        int ParticipantCount,
        double AverageSolvedTasks,
        double? AverageTimeMilliseconds,
        double? AverageMemoryBytes);

    private sealed record LeaderboardTask(Guid TaskId, int OrderNo, string Name, int TestCount);
    private sealed record LeaderboardAttempt(string UserId, Guid TaskId, TimeSpan Time, long MemoryBytes);
    private sealed record ScoredAttempt(LeaderboardAttempt Attempt, double Score);
}
