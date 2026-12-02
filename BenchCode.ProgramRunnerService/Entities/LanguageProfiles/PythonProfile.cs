namespace BenchCode.ProgramRunnerService.Entities.LanguageProfiles;

public class PythonProfile : LanguageProfile
{
    public override string Id => "python";
    public override string SourcePath => "main.py";
    public override string ArtifactPath => "/workspace/main.py";

    protected override StageOptions BuildOptions => new(
        Image: "python:3.15.2-slim",
        Cmd:
        [
            "python",
            "-m",
            "py_compile",
            "main.py"
        ],
        Limits: new(1536L << 20, 2_000_000_000, 256, TimeSpan.FromSeconds(30), 128L << 20)
    );

    protected override StageOptions RunOptions => new(
        Image: "python:3.15.2-slim",
        Cmd:
        [
            "sh",
            "-c",
            "exec python main.py < input.txt"
        ],
        Limits: new(512L << 20, 1_000_000_000, 256, TimeSpan.FromSeconds(4), 32L << 20)
    );
}