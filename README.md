# ![FSH Toolkit](src/main/resources/META-INF/pluginIcon.svg) JetBrains Plugin: FSH Toolkit

A plugin that adds support for the [FHIR® Shorthand language](https://build.fhir.org/ig/HL7/fhir-shorthand/index.html)
(_FSH_), the [IG Publisher](https://github.com/HL7/fhir-ig-publisher) and [SUSHI](https://github.com/FHIR/sushi/)
tools, the _ig.ini_ file, the [FHIRPath language](https://hl7.org/fhirpath/), and provides some FHIR® utilities.

<p align="center">

![GitHub](https://img.shields.io/github/license/qligier/jetbrains-plugin-fss?style=flat-square)
![GitHub release (latest SemVer)](https://img.shields.io/github/v/release/qligier/jetbrains-plugin-fss?style=flat-square)
![GitHub last commit](https://img.shields.io/github/last-commit/qligier/jetbrains-plugin-fss?style=flat-square)
![JDK 21](https://img.shields.io/badge/JDK-21-blue?style=flat-square)
[![JETBRAINS-Marketplace](https://img.shields.io/badge/JETBRAINS-Marketplace-f8015f)](https://plugins.jetbrains.com/plugin/25435-fhir-and-sushi-support)
</p>

## FSH Toolkit

This plugin adds, for FSH files:

- Syntax highlighting, including the parameters of parameterized RuleSets and their `{param}` placeholders;
- Block and line commenting actions (`Comment with Line Comment` and `Comment with Block Comment`);
- Go to declaration (Ctrl+click) on the names and ids of FSH entities and aliases, across the project;
- Quick documentation (on hover, or Ctrl+Q) of `insert` rules: the rules of the inserted RuleSet, with the arguments
  in place of the parameters, as SUSHI substitutes them;
- Parameter name hints before the arguments of `insert` rules (`insert bundleEntry(type = Ingredient, id = Histidinum)`);
- Auto-completion and validation of the severity of invariants (`#error` or `#warning`), in `Severity:` and in
  `* severity =` rules;
- Auto-completion and validation of the usage of instances (`#example`, `#definition` or `#inline`).

For the `ig.ini` file:

- Syntax highlighting;
- Auto-completion of the `IG.template` property value;
- Annotations for missing required properties;
- Structure view of the sections and their properties.

For the `sushi-config.yaml` file:

- Annotations for the following issues:
    - Duplicate properties with different casing (e.g., `releaseLabel` and `releaselabel`);
    - Properties used with a too-old FHIR version (e.g., `copyrightLabel` with FHIR R4);
- Auto-completion for some properties (through a JSON Schema);
- Validation of some property values (through a JSON Schema).

For the `publication-request.json` file:

- Auto-completion, documentation and validation of the properties (through a JSON Schema);
- Inspections for what the IG Publisher checks before a publication: properties missing or not allowed for a
  withdrawal or a first publication, invalid values, a package id, version or path that do not match
  `sushi-config.yaml`, and an unusual version label or path, with quick fixes.

For FHIRPath expressions, in `.fhirpath` files and in the `Expression:` of FSH invariants:

- Syntax highlighting;
- Syntax errors;
- Brace matching;
- Regular expression highlighting in the first argument of `matches()`, `matchesFull()` and `replaceMatches()`.

FHIR® utilities:

- A FHIR® resource visualizer for `OperationOutcome` resources (e.g. the result of a validation), from the open file or
  from the clipboard, in _Tools | FSH Toolkit_ (or through _Find Action_, Ctrl+Shift+A). It lists the issues by severity, with a search field and severity
  filters, and shows the details of the selected issue: the message (long validator messages are split into readable
  lists), the expression, the source position, the message ID and the other extensions.

### Screenshots

<table><tbody>
  <tr>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/fsh1.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/fsh1.png" alt="FSH (1)"/>
        </a>
    </td>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/fsh2.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/fsh2.png" alt="FSH (2)"/>
        </a>
    </td>
  </tr>
  <tr>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/igini1.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/igini1.png" alt="ig.ini (1)"/>
        </a>
    </td>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/igini2.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/igini2.png" alt="ig.ini (2)"/>
        </a>
    </td>
  </tr>
  <tr>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config1.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config1.png" alt="sushi-config.yaml (1)"/>
        </a>
    </td>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config2.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config2.png" alt="sushi-config.yaml (2)"/>
        </a>
    </td>
  </tr>
  <tr>
    <td>
        <a href="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config1.png">
            <img src="https://raw.githubusercontent.com/qligier/jetbrains-plugin-fss/refs/heads/master/.github/images/sushi-config1.png" alt="sushi-config.yaml (3)"/>
        </a>
    </td>
    <td></td>
  </tr>
</tbody>
</table>

### Notice

The logo is derived from [Burn Fire Flame Hot](https://www.svgrepo.com/svg/404501/burn-fire-flame-hot), published
under [Creative Commons Zero](https://creativecommons.org/publicdomain/zero/1.0/) license.

_FHIR® is the registered trademark of HL7. This project is not officially endorsed by or affiliated with HL7, the
FHIR® community, or any related organizations._
