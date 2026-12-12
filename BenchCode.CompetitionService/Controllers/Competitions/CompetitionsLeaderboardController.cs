using BenchCode.CompetitionService.Entities;
using BenchCode.Shared;
using BenchCode.Shared.Entities;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace BenchCode.CompetitionService.Controllers.Competitions;

[ApiController]
[Route("internal/competitions")]
public sealed class CompetitionsLeaderboardController(CompetitionDbContext db) : ControllerBase
{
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
            participantQuery = participantQuery.Where(item => !item.IsHidden || item.UserId == userId);

        var participants = await participantQuery
            .Select(item => item.UserId)
            .ToListAsync(cancellationToken);

        var tasks = await db.Tasks.AsNoTracking()
            .Where(item => item.CompetitionVersionId == version.Id && !item.IsArchived)
            .OrderBy(item => item.OrderNo)
            .Select(item => new LeaderboardTask(item.Id, item.OrderNo, item.Name, item.Tests.Count))
            .ToListAsync(cancellationToken);

        var participantIds = participants.ToArray();
        var taskIds = tasks.Select(task => task.TaskId).ToArray();
        var submissionsQuery = db.Submissions.AsNoTracking()
            .Where(item =>
                item.CompetitionId == id &&
                item.CompetitionVersion == version.VersionNumber &&
                item.Status == SubmissionStatus.Finished &&
                participantIds.Contains(item.UserId) &&
                taskIds.Contains(item.TaskId));
        if (version.EndTime is not null)
            submissionsQuery = submissionsQuery.Where(item => item.SubmittedAt <= version.EndTime.Value);

        var submissions = await submissionsQuery
            .Include(item => item.Runs)
            .ToListAsync(cancellationToken);

        var leaderboardParticipants = participants
            .Select(participantId => new LeaderboardParticipant(
                participantId,
                submissions
                    .Where(submission => submission.UserId == participantId)
                    .OrderBy(submission => submission.SubmittedAt)
                    .Select(submission => new LeaderboardSubmission(
                        submission.Id,
                        submission.TaskId,
                        submission.SubmittedAt,
                        submission.Verdict,
                        submission.Runs.Count == 0
                            ? null
                            : submission.Runs.Max(run => run.Time.TotalMilliseconds),
                        submission.Runs.Count == 0
                            ? null
                            : submission.Runs.Max(run => run.MemoryBytes),
                        submission.Runs.Count(run => run.Verdict == Verdict.OK)))
                    .ToArray()))
            .ToArray();

        return Ok(new LeaderboardResponse(
            id,
            version.VersionNumber,
            leaderboardParticipants,
            tasks));
    }

    public sealed record LeaderboardResponse(
        string CompetitionId,
        int Version,
        IReadOnlyList<LeaderboardParticipant> Participants,
        IReadOnlyList<LeaderboardTask> Tasks);

    public sealed record LeaderboardParticipant(
        string UserId,
        IReadOnlyList<LeaderboardSubmission> Submissions);

    public sealed record LeaderboardTask(
        Guid TaskId,
        int OrderNo,
        string Name,
        int TotalTests);

    public sealed record LeaderboardSubmission(
        Guid SubmissionId,
        Guid TaskId,
        DateTimeOffset SubmittedAt,
        Verdict? Verdict,
        double? TimeMilliseconds,
        long? MemoryBytes,
        int PassedTests);
}
