# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Security

- Spring Boot 4.1.4, which brings Tomcat 11.0.30 without the RewriteValve advisory (GHSA-hjgg-fgrg-v37h).

### Added

- Added: hexagonal multi-tenant identity core — Tenant and Member aggregates with a 4x5 role matrix, InviteMember/ChangeRole/CheckAccess use cases, an in-memory persistence adapter, and a Spring Security JWT adapter whose RSA keys are generated at run time.
- Initial project structure from the factory utility template.
