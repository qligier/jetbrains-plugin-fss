# Changelog

All notable changes to this project will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.2.0] - 2026-12-08

### Added

- Go to the declaration of FSH entities (Ctrl+click or Ctrl+B): parents, `InstanceOf`, value sets, code systems, invariants,
  RuleSets, extensions, types, `Reference(…)` and `Canonical(…)` targets, instances and aliases, by name or by id, across
  the project.
- Add a structure view for the `ig.ini` file, listing its sections and their properties.
- Add a FHIR resource visualizer, in the new _Tools | FSH Toolkit_ menu, which opens a FHIR R4 resource from the open
  file or from the clipboard. Only the `OperationOutcome` resource is supported for now: its issues are listed with
  their severity, location and code, can be searched and filtered by severity, and the details of each issue are shown
  next to the list. Long validator messages are split into readable lists, and the known issue extensions (source
  position, message ID, issue source…) are shown, as well as any other extension.
- Add the FHIRPath language, in `.fhirpath` files and in the `Expression:` of FSH invariants: syntax highlighting,
  syntax errors and brace matching. The regular expressions given to `matches()`, `matchesFull()` and
  `replaceMatches()` are highlighted as regular expressions. The parser follows the FHIRPath 3.1.0 ballot grammar,
  which also accepts every FHIRPath 2.0.0 expression.
- Add the auto-completion of the severity of FSH invariants, `#error` or `#warning`, in the `Severity:` metadata and in
  `* severity =` rules. The codes also match when typed without their `#`. An inspection reports any other value, and a
  second value in `Severity:`, with a quick fix to replace an invalid value (`#Error`, `error`…) with the right code.
- Add the same auto-completion and inspection for the `Usage:` of FSH instances: `#example`, `#definition` or `#inline`.
- Add support for the `publication-request.json` file: a JSON Schema for the auto-completion, documentation and
  validation of its properties, and inspections (under "FHIR") for what the IG Publisher checks before a publication,
  without the publication history: properties missing or not allowed for a withdrawal or a first publication, a
  version that is not SemVer, an absolute `changes` URL, quotes in `descmd`, a package id, version or path that do not
  match `sushi-config.yaml`, and an unusual version label or path. Quick fixes add, remove or replace the property.
- Highlight the parameters of parameterized FSH RuleSets, in the declaration and as `{param}` placeholders in the body,
  even inside strings, codes and words, wherever SUSHI substitutes them (not in comments). Their color is set in
  _Settings | Editor | Color Scheme | FSH_, under "RuleSet parameter".
- Show the rules inserted by an FSH `insert` rule in its quick documentation (on hover, or with Ctrl+Q): the rules of
  the RuleSet, with the arguments in place of the parameters, as SUSHI reads and substitutes them (escapes, `[[ ]]`
  arguments, `{ param }` with spaces, insert rules in the RuleSet). It also tells why SUSHI would not insert it: a
  wrong number of arguments, or arguments for a RuleSet without parameters.
- Show the parameter names of the RuleSet as inlay hints before the arguments of FSH `insert` rules
  (`insert bundleEntry(type = Ingredient, id = Histidinum)`); Ctrl+click on a hint goes to the parameter. An argument
  that is already the parameter name gets no hint. They can be turned off in
  _Settings | Editor | Inlay Hints | Parameter names_.

## [0.1.0] - 2026-11-26

### Changed

- Rename the plugin to "FSH Toolkit", to respect both the FHIR® Trademark and JetBrains' guidelines against using the
  word "support" in the plugin name.
- Update the `sushi-config.yaml` specifications to v3.20.0.
- Replace the TextMate grammar of FSH files with a native lexer, parser and syntax highlighter. The plugin no longer
  depends on the TextMate Bundles plugin.
- Update the list of template suggestions in the `ig.ini` file.
- Turn the `ig.ini` and `sushi-config.yaml` annotations into inspections (one per check, under "FHIR"), so they can be
  disabled,  re-leveled or suppressed in the inspection settings.

### Fixed

- Fix the FHIR version detection in the `sushi-config.yaml` file annotator. Version-dependent properties are now
  correctly checked.
- Fix the file icon of the `sushi-config.yaml` file.

## [0.0.7] - 2026-04-01

### Added

- Implement support for the `sushi-config.yaml` file: annotations, auto-completion and validation of properties (when
  possible)

## [0.0.6] - 2025-12-21

### Added

- Advertise support for the 2025.3 release of JetBrains IDEs

### Fixed

- Restore syntax highlighting of some keyword that were followed by an alias
  ([#16](https://github.com/qligier/fsh.tmbundle/issues/16))

## [0.0.5] - 2025-04-25

### Added

- Advertise support for the 2025.1 release of JetBrains IDEs

## [0.0.4] - 2024-11-29

### Added

- Advertise support for the 2024.3 release of JetBrains IDEs ([#17](https://github.com/qligier/fsh.tmbundle/issues/17))

## [0.0.3] - 2024-10-26

### Fixed

- Fix the TextMate inclusion in the automated release build ([#15](https://github.com/qligier/fsh.tmbundle/issues/15))

## [0.0.2] - 2024-10-09

### Added

- Add support for the ig.ini file: syntax highlighting, annotator, completion and some other features

### Fixed

- Replace a non-fixed width lookbehind with an atomic group ([#1](https://github.com/qligier/fsh.tmbundle/issues/1))

## [0.0.1] - 2024-09-29

### Added

- Initial scaffold created
  from [IntelliJ Platform Plugin Template](https://github.com/JetBrains/intellij-platform-plugin-template)

[Unreleased]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.2.0...HEAD

[0.2.0]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.1.0...v0.2.0

[0.1.0]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.7...v0.1.0

[0.0.7]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.6...v0.0.7

[0.0.6]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.5...v0.0.6

[0.0.5]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.4...v0.0.5

[0.0.4]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.3...v0.0.4

[0.0.3]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.2...v0.0.3

[0.0.2]: https://github.com/qligier/jetbrains-plugin-fss/compare/v0.0.1...v0.0.2

[0.0.1]: https://github.com/qligier/jetbrains-plugin-fss/commits/v0.0.1
