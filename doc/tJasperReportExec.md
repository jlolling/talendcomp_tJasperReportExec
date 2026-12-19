# tJasperReportExec

Talend component to run JasperReports inside a job: it compiles a report design (`.jrxml`), fills it with data and exports it into a file (PDF, Excel, Word, HTML and more).

> **Applies to:** component version 8.2 (`pom.xml`), JasperReports library 7.0.0, code state December 2026.

## Contents

1. [How it works](#how-it-works)
2. [Installation](#installation)
3. [Quick start](#quick-start)
4. [Basic settings](#basic-settings)
5. [Advanced settings](#advanced-settings)
6. [Data sources](#data-sources)
7. [Report parameters](#report-parameters)
8. [Output types](#output-types)
9. [Report deployment](#report-deployment)
10. [Additional libraries and fonts](#additional-libraries-and-fonts)
11. [Return values and error handling](#return-values-and-error-handling)
12. [Scenarios](#scenarios)
13. [Migrating from version 7 and older](#migrating-from-version-7-and-older)
14. [Known limitations](#known-limitations)
15. [Troubleshooting](#troubleshooting)

## How it works

1. **Compile:** the `.jrxml` file is compiled into a `.jasper` file in the same folder, but only if the `.jasper` file is missing or older than the `.jrxml` file.
2. **Fill:** the report is filled from a database connection, an XML file, a CSV file or with empty records.
3. **Export:** the filled report is written as one file into the target directory.

The component has no input or output flow. It is connected with triggers (*OnSubjobOk*, *Run if* ...) or an *Iterate* link, so one job can create many reports in a loop.

## Installation

- The component needs a Talend Studio and a job runtime with **Java 17** (Talend 8 or [Talaxie](https://talaxie.github.io/)).
- Copy the folder `tJasperReportExec` (from a release or from `target/components` after `mvn install`) into the user component folder of your Studio. It contains the component and its libraries.
- How to set up the user component folder is described on the [help page for custom components](https://jan-lolling.de/).
- After a restart the component is in the palette under **Business_Intelligence/Jasper**.

Reports are designed with [Jaspersoft Studio](https://www.jaspersoft.com/products/jaspersoft-community) **7**. See [Migrating](#migrating-from-version-7-and-older) for older reports.

## Quick start

1. Open the database connection with a connection component, for example `tPostgresqlConnection`.
2. Connect it with *OnSubjobOk* to a `tJasperReportExec`.
3. **Jrxml File:** `"/data/reports/shipping_report.jrxml"`
4. **Datasource:** *Database Connection*, **Connection:** the connection component
5. **Output Type:** PDF, **Target Directory:** `"/data/output"`, **Output Filename:** `"shipping_report"`
6. Add the parameters of the report to the table **Report Parameters**.
7. Run the job. The path of the created file is in `((String) globalMap.get("tJasperReportExec_1_OUTPUT_FILE"))`.

## Basic settings

The column *Input* names the kind of field:

| Input | Meaning |
|---|---|
| **Java code** (type) | Text field. The content is put into the generated job code as a Java expression of the given type: text in double quotes (`"report_out"`), numbers without. Context variables, `globalMap` values and method calls are possible (`context.my_value`). |
| **Selection** | One value of a list. |
| **Check box** | On or off. |
| **Table** | Rows with own columns. |

Selections and check boxes are fixed when the job code is generated and cannot be set by a context variable.

| Setting (UI label) | Internal name | Input | Required | Default | Description |
|---|---|---|---|---|---|
| Jrxml File | `JRXML_FILE` | Java code (String, file path) | yes | – | Design file of the main report. Sub reports and resources are found relative to this file. See [Report deployment](#report-deployment). |
| Only compile report | `ONLY_COMPILE` | Check box | yes | false | Only creates the `.jasper` files. All settings for data source, output and report parameters are hidden and not used. See [Scenario 3](#scenario-3-compile-once-run-in-parallel). |

### Data source

Only visible without *Only compile report*. The other fields depend on the selected data source, see [Data sources](#data-sources).

| Setting (UI label) | Internal name | Input | Required | Default | Description |
|---|---|---|---|---|---|
| Datasource | `DATASOURCE` | Selection | yes | Database Connection | *Database Connection*, *XML file*, *CSV file* or *Dummy Records*. |
| Connection | `CONNECTION` | Selection (component) | | – | *Database Connection:* the connection component of the job. |
| XML file | `XML_DS_FILE` | Java code (String, file path) | yes | `"/path/to/xmlfile"` | *XML file:* the data file. |
| Use select expression from report | `XML_USE_SELECT_EXPR_FROM_REPORT` | Check box | no | true | *XML file:* uses the query of the report as XPath expression for the records. |
| Select Expression | `XML_SELECT_EXPR` | Java code (String) | no | `"."` | *XML file*, only visible if the option above is off: XPath expression to the loop element. If empty, the query of the report is used. |
| Date pattern | `XML_DATE_PATTERN` | Java code (String) | no | `"dd.MM.yyyy"` | *XML file:* pattern to read date values. |
| Number pattern | `XML_NUMBER_PATTERN` | Java code (String) | no | `"###0.00;-###0.00"` | *XML file:* pattern to read numbers. |
| CSV file | `CSV_DS_FILE` | Java code (String, file path) | yes | `"/path/to/csvfile"` | *CSV file:* the data file. |
| Use header line (and read column names from it) | `CSV_USE_HEADER` | Check box | no | true | *CSV file:* takes the column names from the first line. |
| Column names separated by column separator | `CSV_COLUMN_LIST` | Java code (String) | yes | `"COLUMN_0;COLUMN_1;COLUMN_2"` | *CSV file*, only visible without header line: names of the columns, separated by the **column separator** set below. They must match the field names of the report. |
| Charset | `CSV_CHARSET` | Java code (String) | no | `"UTF-8"` | *CSV file:* charset of the file. |
| Row separator | `CSV_ROW_DELIMITER` | Java code (String) | no | `"\n"` | *CSV file:* end of a record. The default also reads files with Windows line ends (`\r\n`). |
| Column separator | `CSV_COL_DELIMITER` | Java code (String) | no | `";"` | *CSV file:* one character. Only the first character is used. |
| Date/time pattern | `CSV_DATE_PATTERN` | Java code (String) | no | `"yyyy-MM-dd HH:mm:ss"` | *CSV file:* pattern to read date values. If empty: `yyyy-MM-dd HH:mm:ss.SSS`. |
| Number pattern | `CSV_NUMBER_PATTERN` | Java code (String) | no | `"###0.00;-###0.00"` | *CSV file:* pattern to read numbers. If empty: `##0.###`. |
| Number records | `DUMMY_DS_NUMBER_RECORDS` | Java code (int) | yes | `1` | *Dummy Records:* number of empty records. |

### Output configuration

| Setting (UI label) | Internal name | Input | Required | Default | Description |
|---|---|---|---|---|---|
| Output Type | `OUTPUT_TYPE` | Selection | yes | PDF | File format. See [Output types](#output-types). |
| Output Locale | `OUTPUT_LOCALE` | Java code (String) | no | `"de"` | Sets the report parameter `REPORT_LOCALE`, for example `"de_DE"` or `"en-GB"`. It affects number, date and currency formats and the selection of resource bundles. If empty, the locale of the Java runtime is used. |
| Target Directory | `OUTPUT_DIR` | Java code (String, directory) | yes | – | Directory of the output file. |
| Output Filename | `OUTPUT_FILENAME` | Java code (String) | yes | `"report_out"` | File name **without** extension. The extension of the output type is always added. |
| Overwrite Output | `OVERWRITE_FILES` | Check box | no | true | On: an existing file is overwritten. Off: the component fails if the file already exists, and the file stays unchanged. |
| Create Directory if necessary | `CREATE_DIRS` | Check box | no | true | Creates the target directory including its parent directories. Off: the component fails if the directory does not exist. |
| Sequential Filenames | `SEQUENTIAL_FILENAMES` | Check box | no | true | Adds `_` and the current time to the file name, for example `report_out_20261219_073000.pdf`. |
| Timestamp Pattern | `TIMESTAMP_PATTERN` | Java code (String) | yes | `"yyyyMMdd_HHmmss"` | Only visible with *Sequential Filenames*: pattern (`SimpleDateFormat`) of the time. |

### Report Parameters

| Setting (UI label) | Internal name | Input | Required | Default | Description |
|---|---|---|---|---|---|
| Report Parameters | `REPORT_PARAMS` | Table | no | empty | Values for the parameters of the report. See [Report parameters](#report-parameters). |
| Delimiter for Param. Value Collection | `COLLECTION_DELIMITER` | Java code (String) | no | `"\|"` | Separates the values of a collection. Must not be empty if a collection is used. |
| Check parameters | `CHECK_PARAMETERS` | Check box | no | false | Compares the given parameters with those of the report before it is filled. |
| Date Format for Param. Values | `CONVERSION_PATTERN` | Java code (String) | no | `"yyyy-MM-dd"` | Pattern to convert a String into *Date* or *Timestamp*, and a date into *String*. |

## Advanced settings

| Setting (UI label) | Internal name | Input | Default | Description |
|---|---|---|---|---|
| Use Caching for Design Files | `USE_CACHING` | Check box | false | Keeps the loaded report designs in memory for the runtime of the job. Changes of a `.jrxml` file while the job runs are then not recognised. Compiled reports are always kept in memory. |
| Use Always the Java Compiler | `USE_JAVA_AS_LANG` | Check box | false | Compiles the report with the language Java, whatever language the report design declares. The expressions in the report must be valid Java. |
| List Report Parameters | `LIST_PARAMETERS` | Check box | false | Only visible with *Check parameters*: prints name and type of all parameters of the report. |
| Die On Error | `DIE_ON_ERROR` | Check box | true | See [Return values and error handling](#return-values-and-error-handling). |

### Options for Excel

Only visible for the output types XLS and XLSX.

![Options for Excel](tJasperReportExec_xlsx_options.png)

| Setting (UI label) | Internal name | Input | Default | Description |
|---|---|---|---|---|
| Detect cell type | `XLS_IS_DETECT_CELL_TYPE` | Check box | true | Sets the cell type (number, date, text) according to the value. Off: all cells are text. |
| Use white page background | `XLS_IS_WHITE_PAGE_BACKGROUND` | Check box | false | Fills the cell background with white. Off: no background, the grid lines stay visible. |
| Remove empty space between rows | `XLS_IS_REMOVE_EMPTY_SPACE_BETWEEN_ROWS` | Check box | true | Any gap in the report design, even a very small one, creates an extra row. This option removes these rows. Recommended. |
| Remove empty space between columns | `XLS_IS_REMOVE_EMPTY_SPACE_BETWEEN_COLUMNS` | Check box | true | The same for columns. Recommended. |
| One sheet per page | `XLS_IS_ONE_PAGE_PER_SHEET` | Check box | false | Every page of the report becomes a sheet. |
| Template file | `XLS_WORKBOOK_TEMPLATE` | Java code (String, file path) | – | Existing workbook the report is written into. |
| Keep template sheets | `XLS_WORKBOOK_TEMPLATE_KEEP_SHEETS` | Check box | false | On: the sheets of the template stay in the output file. Off: they are removed, only other content like styles or macros is used. No effect without template file. |

### PDF Options

Only visible for the output type PDF.

![PDF options](tJasperReportExec_pdf_options.png)

| Setting (UI label) | Internal name | Input | Default | Description |
|---|---|---|---|---|
| Compressed | `PDF_IS_COMPRESSED` | Check box | false | Compresses the content of the file. |
| Create Bookmarks | `PDF_IS_CREATING_BATCH_MODE_BOOKMARKS` | Check box | false | Creates a bookmark for the report (batch mode bookmarks of JasperReports). |
| Encrypt Document | `PDF_IS_ENCRYPTED` | Check box | false | Protects the file with a password. |
| 128 Bit Key | `PDF_IS_128_BIT_KEY` | Check box | true | Only visible with encryption: uses a 128 bit key instead of a 40 bit key. |
| Password | `PDF_PASSWORD` | Java code (String) | – | Only visible with encryption: password needed to open the file (user password). |
| Author | `PDF_AUTHOR` | Java code (String) | – | Document property. |
| Creator | `PDF_CREATOR` | Java code (String) | `"TIBCO JasperReports and Talend \| Job: " + jobName` | Document property. |
| Title | `PDF_TITLE` | Java code (String) | – | Document property. |
| Subject | `PDF_SUBJECT` | Java code (String) | – | Document property. |
| PDF Version | `PDF_VERSION` | Selection | Version 1.4 | PDF version 1.2 to 1.7. |
| PDF/A Conformance | `PDF_A_CONFORMANCE` | Selection | No Conformance | *PDF/A 1A* or *PDF/A 1B* for archiving. |
| Path to the ICC profile | `ICC_PROFILE_PATH` | Java code (String, file path) | – | Color profile. Needed for PDF/A: without it the export fails. |
| Default PDF font resource | `DEFAULT_EMBEDDED_PDF_FONT_RESOURCE` | Java code (String) | `"net/sf/jasperreports/fonts/dejavu/DejaVuSans.ttf"` | Class path of the font that is embedded for texts without an own font. |
| Keywords | `PDF_KEYWORDS` | Java code (String) | – | Document property. |

## Data sources

### Database Connection

The report runs its own SQL query on the connection of a Talend connection component. The connection must be opened before this component starts, and it is not closed by this component. Sub reports can use the same connection with the expression `$P{REPORT_CONNECTION}`.

### CSV file

The field names of the report must match the column names, either from the header line or from the list of column names.

![CSV data source](tJasperReportExec_csv_datasource.png)

### XML file

The XPath expression for the records comes from the query of the report or from *Select Expression*. The date and number patterns tell how to read the values in the file.

The component also sets the report parameters `XML_FILE` and `XML_DATA_DOCUMENT`, which are needed for sub reports (see [Scenario 2](#scenario-2-xml-file-with-a-sub-report)).

### Dummy Records

Provides the given number of records in which all fields are `null`. It corresponds to the *Empty Data Source* (One Empty Record) of Jaspersoft Studio. Use it for reports that only arrange sub reports or only show parameters.

## Report parameters

| Column (UI label) | Internal name | Input | Description |
|---|---|---|---|
| Name | `PARAM_NAME` | Java code (String) | Name of the parameter as in the report, case-sensitive. |
| Value | `PARAM_VALUE` | Java code (any type) | Value. If empty, `null` is set. |
| Convert to Type | `PARAM_TYPE` | Selection | *Don't convert* (default): the value must already have the Java type of the report parameter. Otherwise the value is converted into the selected type. |
| ... and to Collection | `PARAM_IS_COLLECTION` | Check box | The value is a String with several values. It is split at the delimiter, every value is converted, and the report gets a `java.util.List`. Has no effect with *Don't convert*. |

Best is an expression that has already the right type. The conversion is meant for values that only exist as String, like context variables:

| Type | Rules for String values |
|---|---|
| Int, Long, Short, Double, Float | English number format: `.` as decimal separator, `,` as grouping separator |
| BigDecimal | `.` as decimal separator, no grouping. An empty String becomes `null`. |
| Boolean | only `true` or `false` in lower case |
| Date, Timestamp | according to *Date Format for Param. Values* |

In collections every character of the delimiter separates values, and empty values are skipped.

Examples:

| Report parameter | Value | Convert to Type | Collection |
|---|---|---|---|
| `country` (String) | `"Germany"` | Don't convert | |
| `day` (Date) | `TalendDate.getCurrentDate()` | Don't convert | |
| `day` (Date) | `"2026-12-19"` | Date | |
| `ids` (Collection) | `"1\|2\|3"` | Int | x |

**Check parameters** stops with an error if

- a given parameter does not exist in the report,
- the type of a value does not fit the type of the report parameter,
- a report parameter marked *Is For Prompting* is not given, even if it has a default value.

## Output types

| Output Type | Extension | Remarks |
|---|---|---|
| PDF | `.pdf` | See [PDF Options](#pdf-options). |
| XLS, XLSX | `.xls`, `.xlsx` | See [Options for Excel](#options-for-excel). |
| CSV | `.csv` | Fixed format: UTF-8, separator `\|`, all values in double quotes, line end `\n`. |
| TEXT | `.txt` | UTF-8. The report must define the page size in characters, see below. |
| HTML | `.html` | UTF-8. |
| DOCX, ODT, ODS, PPTX, RTF | as the type | No further options. |

For **TEXT** add these properties to the report (in Jaspersoft Studio: report > *Properties > Advanced > Properties*). Without them the export fails:

```xml
<property name="net.sf.jasperreports.export.text.page.width" value="100"/>
<property name="net.sf.jasperreports.export.text.page.height" value="60"/>
```

## Report deployment

### Sub reports and compiling

- Only the `.jrxml` files have to be deployed. The job user needs **write permission** in the report folder, because the `.jasper` files are created there.
- The component follows the sub reports of the main report, also over several levels and in report books, and compiles them if needed. A sub report path is relative to the folder of the report that contains it, or absolute.
- The path can be **any expression**: a plain text (`"sub.jasper"`), a parameter (`$P{subreport}`), a folder plus a name (`$P{folder} + "/sub.jasper"`) or values of the current record (`"sub_" + $F{type} + ".jasper"`). Sub reports whose path is only known at runtime are compiled when the report is filled and reaches them. A relative path is then searched in the folders of all reports used so far.
- *Only compile report* compiles sub reports with a plain text as path. With an expression it uses the last quoted text as file name and compiles the file if it exists in the folder of the report. Compile all other sub reports with an own `tJasperReportExec`, if you want to run reports in parallel.
- Versions 8.0 and 8.1 compile the sub reports only if the main report has the attribute `sectionType="Band"` in its root element. This is fixed in version 8.2.
- If a report refers to a `.jrxml` file, the component **changes the report file**: all `.jrxml` references become `.jasper`, and the unchanged file is kept as `<name>.jrxml.original`. Refer to `.jasper` files in your reports to avoid this.

### Resource bundles and other resources

The folders of the main report and of its sub reports are added to the class path. Resource bundles (`.properties` files) are found if they are in the same folder as the report.

### Images

Use a report parameter for the base path of images, and set it from a context variable:

```
$P{imageBasePath} + "/products/product_" + $F{product_id} + ".jpg"
```

## Additional libraries and fonts

The component contains the JasperReports library with the modules for PDF (including encryption), Excel (POI), XPath, functions, JSON data adapters and the DejaVu fonts. Other features need additional libraries, which you load with `tLibraryLoad` **before** this component starts:

| Feature | JasperReports module (version 7.0.0) |
|---|---|
| Charts | `jasperreports-charts` |
| Barcodes (Barcode4j) | `jasperreports-barcode4j` |
| Barcodes (Barbecue) | `jasperreports-barbecue` |
| Report language Groovy | `jasperreports-groovy`, or use the option *Use Always the Java Compiler* |

The modules are on Maven Central in the group `net.sf.jasperreports`. Load also their dependencies.

**Fonts:** export the font in Jaspersoft Studio as font extension (*Preferences > Jaspersoft Studio > Fonts > Export*) and load the created jar file with `tLibraryLoad`.

## Return values and error handling

| Return value | Type | Availability | Description |
|---|---|---|---|
| `OUTPUT_FILE` | String | after | Path of the created file |
| `NUMBER_OF_PAGES` | Integer | after | Number of pages of the filled report |
| `REPORT_QUERY` | String | after | Query of the main report |
| `REPORT_FINISHED_SUCCESSFULLY` | Boolean | after | `false` after an error |
| `ERROR_MESSAGE` | String | after | Error message. Not offered in the list of return values in Studio, read it with `((String) globalMap.get("tJasperReportExec_1_ERROR_MESSAGE"))`. |

- **Die On Error on:** an error stops the subjob, as with other components.
- **Die On Error off:** the remaining steps are skipped and the job continues. Nothing is printed, so check `REPORT_FINISHED_SUCCESSFULLY` afterwards, for example in a *Run if* trigger. Only `REPORT_FINISHED_SUCCESSFULLY` is always set by the current run; in a loop the other values can be from an earlier run.
- A report parameter that cannot be converted always throws an error, also without *Die On Error*.

## Scenarios

### Scenario 1: PDF report in an ETL job

After the data are loaded, the report is created and sent by mail. The attachment in `tSendMail` is the return value `OUTPUT_FILE`.

![Report with a database connection](tJasperReportExec_scenario.png)

### Scenario 2: XML file with a sub report

![Report with an XML file](tJasperReportExec_scenario_xml.png)

With an XML file a sub report does not use the data source of the main report, it needs the XML document itself. In Jaspersoft Studio add to the **sub report element** of the main report the parameter `XML_DATA_DOCUMENT` with the expression `$P{XML_DATA_DOCUMENT}`, and leave the connection and data source expressions empty:

![Parameter of the sub report in Jaspersoft Studio](jasperreport_xml_subreport.png)

The sub report has its own XPath query.

### Scenario 3: Compile once, run in parallel

If several jobs or parallel iterations use the same report, they could compile it at the same time and disturb each other. Run one `tJasperReportExec` with *Only compile report* first, and start the parallel executions afterwards. They find up-to-date `.jasper` files and do not compile again.

## Migrating from version 7 and older

- Since version 8.0 the component uses JasperReports **7**, which has a new `.jrxml` format. Reports of older versions cannot be loaded (`Unable to load report`). Open and save them with Jaspersoft Studio 7, and keep the compatibility setting of the Studio at version 7.
- Delete the old `.jasper` files, so that they are compiled again.
- Charts and barcodes are now in separate modules, see [Additional libraries and fonts](#additional-libraries-and-fonts).

## Known limitations

- The path of a dynamic sub report must end with `.jasper` or `.jrxml`.
- Dynamic sub reports are not compiled by *Only compile report*, see [Sub reports and compiling](#sub-reports-and-compiling).

### Fixed in version 8.2

- *XML file* as data source and *Encrypt Document* failed, because libraries were missing in the component.
- Sub reports were not compiled if the main report has no attribute `sectionType`.
- New: sub reports with a path that is only known at runtime are compiled as well.
- *Overwrite Output* switched off: every export failed, and an existing file was emptied.
- *Create Directory if necessary* switched off had no effect. **Jobs with this option off now fail if the directory does not exist.**
- *CSV file* with header line failed if the hidden list of column names was empty.

## Troubleshooting

| Symptom | Cause and solution |
|---|---|
| `jrxml file: ... does not exists or cannot be read` | Wrong path in *Jrxml File*. |
| `Unable to load report` | Report in the format of JasperReports 6 or older. See [Migrating](#migrating-from-version-7-and-older). |
| `Resource not found at: ....jasper` | Wrong path of the sub report, or version 8.0 or 8.1 is used (see [Sub reports and compiling](#sub-reports-and-compiling)). |
| `No Connection or JRDataSource available to fill the report` | The connection component did not run before this component. |
| `Output file ... already exists!` | *Overwrite Output* is off. |
| `Output directory ... does not exist!` | *Create Directory if necessary* is off. |
| `Connection is closed!` | The connection was closed before the report started. |
| `Could not instantiate report compiler: ...JRGroovyCompiler` | The report uses Groovy. Set the language to Java or use *Use Always the Java Compiler*. |
| `The ICC profile is not available to the JVM` | PDF/A without *Path to the ICC profile*. |
| `Character width in pixels or page width in characters must be specified` | Output type TEXT without page size, see [Output types](#output-types). |
| `Input parameters does not match to the report parameters` | Result of *Check parameters*; the message lists the wrong and missing parameters. |
| `Unparseable number` or `Failed to convert string to date` | A value does not fit the rules in [Report parameters](#report-parameters). |
