using Microsoft.EntityFrameworkCore.Migrations;

namespace BenchCode.CompetitionService.Migrations;

public partial class TaskLanguages : Migration
{
    protected override void Up(MigrationBuilder migrationBuilder)
    {
        migrationBuilder.AddColumn<int[]>(
            name: "AllowedLanguages", table: "Tasks", type: "integer[]",
            nullable: false, defaultValue: new[] { 0, 1, 2 });
    }

    protected override void Down(MigrationBuilder migrationBuilder) =>
        migrationBuilder.DropColumn(name: "AllowedLanguages", table: "Tasks");
}
