using BenchCode.ProgramRunnerService.Entities;
using BenchCode.ProgramRunnerService.Entities.LanguageProfiles;
using BenchCode.Shared.Entities;
using Docker.DotNet;

namespace BenchCode.Test.IntegrationTests;

public sealed class ProgramRunnerIntegrationTests
{
    public static TheoryData<string, string> RunnerPrograms => new()
    {
        {
            "cpp",
            """
            #include <iostream>
            #include <string>

            int main() {
                std::string name;
                std::getline(std::cin, name);
                std::cout << "Hello " << name << '\n';
            }
            """
        },
        {
            "java",
            """
            import java.util.Scanner;

            public class Main {
                public static void main(String[] args) {
                    try (var input = new Scanner(System.in)) {
                        System.out.println("Hello " + input.nextLine());
                    }
                }
            }
            """
        },
        {
            "csharp",
            """
            var name = Console.ReadLine();
            Console.WriteLine($"Hello {name}");
            """
        },
        {
            "python",
            """
            name = input()
            print(f"Hello {name}")
            """
        }
    };

    public Verdict Verdict { get; private set; }

    [Theory]
    [MemberData(nameof(RunnerPrograms))]
    [Trait("Category", "DockerIntegration")]
    public async Task Runner_BuildsAndRunsProgram(string language, string source)
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);
        var profile = CreateProfile(language);

        var build = await runner.BuildAsync(profile, source);

        Assert.True(build.Success, $"{language} compilation failed: {build.Error}");
        Assert.NotNull(build.Artifact);

        var result = await runner.RunAsync(
            profile,
            build.Artifact,
            new Shared.Entities.TestCase("world\n", "Hello world\n"));

        Assert.Equal(Verdict.OK, result.Verdict);
        Assert.Equal(0, result.ExitCode);
        Assert.Equal("Hello world\n", result.Stdout);
    }

    [Theory]
    [InlineData("3", Verdict.OK)]
    [InlineData(" 3 \n", Verdict.OK)]
    [InlineData("1", Verdict.WA)]
    [Trait("Category", "DockerIntegration")]
    public async Task PythonRunner_ClassifiesOutput(string expected, Verdict expectedVerdict)
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);
        var profile = new PythonProfile();

        var build = await runner.BuildAsync(profile, "print(input())");

        Assert.True(build.Success, $"Python compilation failed: {build.Error}");
        Assert.NotNull(build.Artifact);

        var result = await runner.RunAsync(
            profile,
            build.Artifact,
            new TestCase("3\n", expected));

        Assert.Equal(expectedVerdict, result.Verdict);
        Assert.Equal("3\n", result.Stdout);
        Assert.Equal(0, result.ExitCode);
    }

    [Fact]
    [Trait("Category", "DockerIntegration")]
    public async Task PythonRunner_ReportsSyntaxErrorsAsBuildFailures()
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);

        var build = await runner.BuildAsync(new PythonProfile(), "def broken(:\n    pass\n");

        Assert.False(build.Success);
        Assert.Contains("SyntaxError", build.Error);
    }

    [Fact]
    [Trait("Category", "DockerIntegration")]
    public async Task PythonRunner_ReportsRuntimeErrors()
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);
        var profile = new PythonProfile();

        var build = await runner.BuildAsync(profile, "raise RuntimeError('intentional failure')");

        Assert.True(build.Success, $"Python compilation failed: {build.Error}");
        Assert.NotNull(build.Artifact);

        var result = await runner.RunAsync(
            profile,
            build.Artifact,
            new TestCase(string.Empty, string.Empty));

        Assert.Equal(Verdict.RE, result.Verdict);
        Assert.NotEqual(0, result.ExitCode);
        Assert.Contains("RuntimeError", result.Stderr);
    }

    [Fact]
    [Trait("Category", "DockerIntegration")]
    public async Task PythonRunner_ReportsTimeouts()
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);
        var profile = new PythonProfile();

        var build = await runner.BuildAsync(profile, "while True:\n    pass\n");

        Assert.True(build.Success, $"Python compilation failed: {build.Error}");
        Assert.NotNull(build.Artifact);

        var result = await runner.RunAsync(
            profile,
            build.Artifact,
            new TestCase(string.Empty, string.Empty));

        Assert.Equal(Verdict.TLE, result.Verdict);
    }

    [Fact]
    [Trait("Category", "DockerIntegration")]
    public async Task PythonRunner_ReportsOutputLimitExceeded()
    {
        using var docker = new DockerClientBuilder().Build();
        var runner = new ProgramRunner(docker);
        var profile = new PythonProfile();

        var build = await runner.BuildAsync(profile, "print('x' * 65537)");

        Assert.True(build.Success, $"Python compilation failed: {build.Error}");
        Assert.NotNull(build.Artifact);

        var result = await runner.RunAsync(
            profile,
            build.Artifact,
            new TestCase(string.Empty, string.Empty));

        Assert.Equal(Verdict.OLE, result.Verdict);
    }

    private static LanguageProfile CreateProfile(string language) => language switch
    {
        "cpp" => new CppProfile(),
        "java" => new JavaProfile(),
        "csharp" => new CSharpProfile(),
        "python" => new PythonProfile(),
        _ => throw new ArgumentOutOfRangeException(nameof(language), language, "Unsupported language")
    };
}
