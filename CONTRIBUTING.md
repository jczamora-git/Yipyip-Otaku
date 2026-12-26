# Contributing to Yipyip Otaku

Thank you for your interest in improving **Yipyip Otaku**!

## Workflow

- **Community contributors:** Fork the repository, create a feature/fix branch from `main`, and open a Pull Request.
- **Project owner (`@jczamora-git`):** May commit directly to `main`.

## Reporting Bugs & Requesting Features

- Use the provided [Bug Report](.github/ISSUE_TEMPLATE/bug_report.yml) or [Feature Request](.github/ISSUE_TEMPLATE/feature_request.yml) templates.
- Remove any personal data, tokens, or sensitive URLs before sharing logs.
- For security vulnerabilities, please follow [SECURITY.md](SECURITY.md) instead of opening a public issue.

## Coding & UI Conventions

- Write idiomatic **Kotlin** and **Jetpack Compose**.
- Reuse existing shared components in `ui/components/` and design tokens in `ui/theme/OtakuTheme.kt`.
- Keep the interface strictly **monochrome** (`#000000`, `#171719`, `#232326`, `#2D2D31`, `#F5F5F5`, `#A3A3A8`, `#68686D`). Avoid introducing decorative purple accents.
- Keep controls compact, rounded, and accessible (respect system insets and touch targets).
- Preserve local-first behavior: do not add analytics, telemetry, tracking, or mandatory accounts.
- Do not bundle copyrighted media or proprietary third-party streaming content.

## Testing Expectations

- Keep changes minimal and scoped to the task.
- Run relevant unit tests (`./gradlew :app:testDebugUnitTest`) and ensure the debug build succeeds (`./gradlew :app:assembleDebug`).
- Describe what you tested (and what you could not test) in your Pull Request.

## Licensing & Attribution

- By contributing to Yipyip Otaku, you agree that your contributions will be licensed under the **GNU General Public License v3.0 (GPL-3.0)** (see [LICENSE](LICENSE)).
- Preserve all upstream copyright notices and attribution in [NOTICE.md](NOTICE.md).
- Do not copy code from incompatible licenses or commit secrets, keystores (`.jks`/`.keystore`), or `local.properties`.
