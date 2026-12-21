# Изменения в текущей ветке

Комплект рассчитан на текущую структуру `feature/code-editor`.

## Заменить

- `BenchCode.AppHost/AppHost.cs`
- `BenchCode.AppHost/BenchCode.AppHost.csproj`
- `.github/workflows/release-please.yml`

## Добавить

- `deploy/Caddyfile`
- `deploy/setup.sh`
- `deploy/README.md`
- `deploy/LOCAL-CHANGES.md`

## Изменить вручную одну строку

В `.gitignore` добавить:

```gitignore
aspire-output/
```

## Не менять

Никакие `Program.cs`, `.csproj` сервисов, `BenchCode.ComposeWebApp/Dockerfile`, код Kotlin/Wasm или файлы БД менять не нужно. Существующий `BenchCode.ComposeWebApp/Dockerfile` используется workflow для сборки `frontend-export`.

В ветке уже существуют `version.txt` и `CHANGELOG.md`, поэтому Release Please настроен в режиме `simple` и эти файлы не надо создавать заново.
