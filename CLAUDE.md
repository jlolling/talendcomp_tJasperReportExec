# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Talend component tJasperReportExec: compiles and runs JasperReports inside a job.
User-facing behaviour and parameters are described in the manual `doc/tJasperReportExec.md`; keep it up to date. The PDF and docx in `doc/` are the outdated manual of old versions.

## Build

```bash
mvn clean install                      # test, assemble component(s), copy them to ${custom_component_folder}
mvn test -Dtest=SomeTest#someMethod   # single test class or method
```

Java 17 (`<release>17</release>`); `cimt-talendcomp-maven-plugin` 5.2.1: the components are assembled in the phase `install`, `mvn package` only builds the jar. `custom_component_folder` is defined in `~/.m2/settings.xml`.

## Structure

- `src/main/java` (`de.jlo.talendcomp.jasperreportexec`): the runtime library. Generated job code calls these classes by fully qualified name.
- `src/main/components/<Name>/`: `<Name>_java.xml` (descriptor), `*.javajet` (code-generation templates), `<Name>_messages.properties` (labels, `LONG_NAME` required) and the icon. A parameter change usually touches all three plus the library.
- Generated at `install`, do not hand-edit: the `<IMPORTS>` block and HEADER `VERSION`/`RELEASE_DATE` in `_java.xml`, and jars in the component folders. Bump the version in `pom.xml`.
- `com/ibm/icu/util/StringTokenizer.java` is a patched copy of the ICU4J class.
- The plugin configuration (componentName) sits at plugin level, not inside the execution.
- Tests: `TestTemplates` translates and compiles the javajet templates, `TestTemplatesGenerated` runs the generated job code with the data sources, output types and options.
- `CLOSED_LIST` values: templates and library get the item `VALUE` (e.g. PDF version `4`), not the `NAME`; `mock-talend-javajet` does the same since 1.1.
