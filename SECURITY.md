# Security Policy

## Supported Versions

Security fixes are prioritized for the latest published stable release of **Yipyip Otaku**.

| Version | Supported |
| --- | --- |
| `1.0.x` (latest) | Yes |
| Older versions | No |

## Reporting a Vulnerability

Please **do not** disclose security vulnerabilities, exploit payloads, credentials, or private keys in public GitHub Issues or Pull Requests.

Instead:
1. If **GitHub Private Vulnerability Reporting** is enabled on this repository, submit a report via the **Security → Advisories → Report a vulnerability** tab.
2. Otherwise, open a minimal issue requesting a private contact channel **without** sharing sensitive technical details.

Include when reporting privately:
- Affected app version (`versionName` / `versionCode`) and Android version.
- Summary of the issue and potential impact.
- Minimal reproduction steps (with sensitive information redacted).

## Scope Notes

- Third-party CloudStream-compatible extensions are maintained independently from Yipyip Otaku. Report vulnerabilities inside specific third-party extensions to their respective maintainers.
- Never commit `.jks`, `.keystore`, `.p12`, `signing.properties`, or `local.properties` files to this repository.
