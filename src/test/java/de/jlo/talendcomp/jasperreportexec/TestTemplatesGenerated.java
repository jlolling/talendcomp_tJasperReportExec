package de.jlo.talendcomp.jasperreportexec;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import de.jlo.talendcomp.javajet.JavaSourceCompiler;
import de.jlo.talendcomp.javajet.JetComponent;
import de.jlo.talendcomp.javajet.mock.FakeNode;
import de.jlo.talendcomp.javajet.mock.FakeProcess;
import net.sf.jasperreports.engine.JasperCompileManager;

/**
 * Generates the job code from the real templates of tJasperReportExec (mock-talend-javajet),
 * compiles and runs it with the different data sources, output types and options.
 * <p>
 * The closed lists have the VALUE of the items (e.g. "4" for the PDF version 1.4), as in Studio.
 */
public class TestTemplatesGenerated {

	/**
	 * Implemented by the compiled job class.
	 */
	public interface ReportJob {

		Map<String, Object> getGlobalMap();

		/** Runs begin and main. */
		void run() throws Exception;

	}

	private static final String CID = "tJasperReportExec_1";

	/** Prints the parameters, one line per record */
	private static final String PARAM_REPORT = """
			<jasperReport name="params" language="java" pageWidth="595" pageHeight="842" columnWidth="555" leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20" whenNoDataType="AllSectionsNoDetail">
				<parameter name="text" class="java.lang.String"/>
				<parameter name="number" class="java.lang.Integer"/>
				<parameter name="day" class="java.util.Date"/>
				<parameter name="list" class="java.util.Collection"/>
				<detail>
					<band height="30">
						<element kind="textField" x="0" y="0" width="555" height="30">
							<expression><![CDATA["text=" + $P{text} + " number=" + $P{number} + " day=" + ($P{day} == null ? null : new java.text.SimpleDateFormat("dd.MM.yyyy").format($P{day})) + " list=" + $P{list}]]></expression>
						</element>
					</band>
				</detail>
			</jasperReport>
			""";

	/** The text exporter needs the page size in characters */
	private static final String TEXT_REPORT = PARAM_REPORT.replace("<parameter name=\"text\"", """
			<property name="net.sf.jasperreports.export.text.page.width" value="100"/>
			<property name="net.sf.jasperreports.export.text.page.height" value="60"/>
			<parameter name="text\"""");

	private static final String XML_REPORT = """
			<jasperReport name="xml" language="java" pageWidth="595" pageHeight="842" columnWidth="555" leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20">
				<query language="xPath"><![CDATA[/items/item]]></query>
				<field name="name" class="java.lang.String">
					<property name="net.sf.jasperreports.xpath.field.expression" value="name"/>
				</field>
				<detail>
					<band height="30">
						<element kind="textField" x="0" y="0" width="555" height="30">
							<expression><![CDATA["item " + $F{name}]]></expression>
						</element>
					</band>
				</detail>
			</jasperReport>
			""";

	private static final String MAIN_REPORT = """
			<jasperReport name="main" language="java" pageWidth="595" pageHeight="842" columnWidth="555" leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20">
				<detail>
					<band height="60">
						<element kind="subreport" x="0" y="0" width="555" height="60">
							<dataSourceExpression><![CDATA[new net.sf.jasperreports.engine.JREmptyDataSource()]]></dataSourceExpression>
							<expression><![CDATA["sub.jrxml"]]></expression>
						</element>
					</band>
				</detail>
			</jasperReport>
			""";

	private static JetComponent component;

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();
	private Path reportDir;
	private Path outputDir;

	@BeforeClass
	public static void loadComponent() {
		component = JetComponent.load(Paths.get("src/main/components/tJasperReportExec"));
	}

	@Before
	public void setupFolders() throws Exception {
		reportDir = folder.newFolder("reports").toPath();
		outputDir = folder.newFolder("output").toPath();
	}

	private static String literal(Object path) {
		return "\"" + path.toString().replace("\\", "\\\\") + "\"";
	}

	private Path write(String fileName, String content) throws Exception {
		return Files.write(reportDir.resolve(fileName), content.getBytes(StandardCharsets.UTF_8));
	}

	private Path employeesReport() throws Exception {
		return Files.copy(Paths.get("input/employees_csv.jrxml"), reportDir.resolve("employees_csv.jrxml"));
	}

	/**
	 * Node with a PDF output into the output folder, without timestamp in the file name.
	 */
	private FakeNode createNode(Path report) {
		FakeNode node = new FakeProcess("report_job").addNode(component.createNode(CID));
		node.setParam("JRXML_FILE", literal(report));
		node.setParam("OUTPUT_DIR", literal(outputDir));
		node.setParam("OUTPUT_FILENAME", "\"out\"");
		node.setParam("SEQUENTIAL_FILENAMES", false);
		return node;
	}

	private FakeNode createCsvNode() throws Exception {
		FakeNode node = createNode(employeesReport());
		node.setParam("DATASOURCE", "CSV_FILE");
		node.setParam("CSV_DS_FILE", literal(Paths.get("input/employees.csv").toAbsolutePath()));
		node.setParam("CSV_USE_HEADER", false);
		node.setParam("CSV_COLUMN_LIST", "\"ID,FirstName,LastName,Position\"");
		node.setParam("CSV_COL_DELIMITER", "\",\"");
		node.setParam("CSV_NUMBER_PATTERN", "\"#####\"");
		return node;
	}

	private FakeNode createDummyNode(Path report) {
		FakeNode node = createNode(report);
		node.setParam("DATASOURCE", "DUMMY_DS");
		return node;
	}

	private static void addReportParam(FakeNode node, String name, String value, String type, boolean collection) {
		node.addTableRow("REPORT_PARAMS", Map.of(
				"PARAM_NAME", "\"" + name + "\"",
				"PARAM_VALUE", value,
				"PARAM_TYPE", type,
				"PARAM_IS_COLLECTION", String.valueOf(collection)));
	}

	private static ReportJob createJob(FakeNode node) throws Exception {
		String className = "ReportJob" + System.nanoTime();
		StringBuilder src = new StringBuilder();
		src.append("package jobgen;\n");
		src.append("public class ").append(className).append(" implements ").append(ReportJob.class.getCanonicalName()).append(" {\n");
		src.append("private final String jobName = \"report_job\";\n");
		src.append("private final java.util.Map<String, Object> globalMap = new java.util.HashMap<>();\n");
		src.append("public java.util.Map<String, Object> getGlobalMap() { return globalMap; }\n");
		src.append("public void run() throws Exception {\n");
		src.append(component.generate(JetComponent.BEGIN, node));
		src.append(component.generate(JetComponent.MAIN, node));
		src.append("}\n}\n");
		try {
			return (ReportJob) new JavaSourceCompiler(TestTemplatesGenerated.class.getClassLoader())
					.compile("jobgen." + className, src.toString())
					.getDeclaredConstructor().newInstance();
		} catch (RuntimeException e) {
			throw new IllegalStateException(e.getMessage() + "\n----- generated job:\n" + src, e);
		}
	}

	private static ReportJob run(FakeNode node) throws Exception {
		ReportJob job = createJob(node);
		job.run();
		return job;
	}

	private static Exception runFails(ReportJob job) {
		try {
			job.run();
		} catch (Exception e) {
			return e;
		}
		fail("The job must fail");
		return null;
	}

	private static Object result(ReportJob job, String name) {
		return job.getGlobalMap().get(CID + "_" + name);
	}

	private static String pdfText(ReportJob job) throws Exception {
		try (PDDocument document = Loader.loadPDF(new File((String) result(job, "OUTPUT_FILE")))) {
			return new PDFTextStripper().getText(document);
		}
	}

	@Test
	public void testCsvToPdf() throws Exception {
		ReportJob job = run(createCsvNode());
		assertEquals(outputDir.resolve("out.pdf").toString(), result(job, "OUTPUT_FILE"));
		assertEquals(true, result(job, "REPORT_FINISHED_SUCCESSFULLY"));
		assertTrue((Integer) result(job, "NUMBER_OF_PAGES") > 0);
		assertNull(result(job, "ERROR_MESSAGE"));
		assertTrue(pdfText(job).contains("Nowmer"));
		assertTrue(Files.exists(reportDir.resolve("employees_csv.jasper")));
	}

	@Test
	public void testCsvWithHeaderLine() throws Exception {
		Path csv = write("data.csv", "ID;FirstName;LastName;Position\n1;Jan;Muster;Developer\n");
		FakeNode node = createCsvNode();
		node.setParam("CSV_DS_FILE", literal(csv));
		node.setParam("CSV_USE_HEADER", true);
		node.setParam("CSV_COL_DELIMITER", "\";\"");
		String text = pdfText(run(node));
		assertTrue(text, text.contains("Muster"));
		// the hidden list of column names is not needed
		node.setParam("CSV_COLUMN_LIST", "");
		text = pdfText(run(node));
		assertTrue(text, text.contains("Muster"));
	}

	@Test
	public void testCsvWithoutHeaderLineNeedsColumnNames() throws Exception {
		FakeNode node = createCsvNode();
		node.setParam("CSV_COLUMN_LIST", "");
		String message = runFails(createJob(node)).getMessage();
		assertTrue(message, message.contains("field list is null or empty"));
	}

	/**
	 * Every output type creates a file with the matching extension.
	 */
	@Test
	public void testAllOutputTypes() throws Exception {
		Path report = write("params.jrxml", TEXT_REPORT);
		for (String type : new String[] { "CSV", "DOCX", "HTML", "ODT", "ODS", "PDF", "RTF", "TXT", "XLS", "XLSX", "PPTX" }) {
			FakeNode node = createDummyNode(report);
			node.setParam("OUTPUT_TYPE", type);
			File file = new File((String) result(run(node), "OUTPUT_FILE"));
			assertEquals("out." + type.toLowerCase(), file.getName());
			assertTrue(type, file.length() > 0);
		}
	}

	@Test
	public void testXmlDataSource() throws Exception {
		FakeNode node = createNode(write("xml.jrxml", XML_REPORT));
		node.setParam("DATASOURCE", "XML_FILE");
		node.setParam("XML_DS_FILE", literal(write("data.xml",
				"<items><item><name>one</name></item><item><name>two</name></item></items>")));
		ReportJob job = run(node);
		String text = pdfText(job);
		assertTrue(text, text.contains("item one") && text.contains("item two"));
		assertEquals("/items/item", result(job, "REPORT_QUERY"));
		// own select expression instead of the query of the report
		node.setParam("XML_USE_SELECT_EXPR_FROM_REPORT", false);
		node.setParam("XML_SELECT_EXPR", "\"/items/item[name='two']\"");
		text = pdfText(run(node));
		assertTrue(text, text.contains("item two"));
		assertFalse(text, text.contains("item one"));
	}

	/**
	 * The sub report gets the XML document as parameter and has its own XPath query.
	 */
	@Test
	public void testXmlSubreport() throws Exception {
		String main = XML_REPORT.replace("</band>", """
				<element kind="subreport" x="0" y="0" width="555" height="30">
					<parameter name="XML_DATA_DOCUMENT">
						<expression><![CDATA[$P{XML_DATA_DOCUMENT}]]></expression>
					</parameter>
					<expression><![CDATA["sub.jasper"]]></expression>
				</element>
				</band>""").replace("<query", """
				<parameter name="XML_DATA_DOCUMENT" class="org.w3c.dom.Document"/>
				<query""");
		write("sub.jrxml", XML_REPORT.replace("/items/item", "/items/other").replace("item \"", "other \""));
		FakeNode node = createNode(write("main.jrxml", main));
		node.setParam("DATASOURCE", "XML_FILE");
		node.setParam("XML_DS_FILE", literal(write("data.xml",
				"<items><item><name>one</name></item><other><name>two</name></other></items>")));
		String text = pdfText(run(node));
		assertTrue(text, text.contains("item one") && text.contains("other two"));
	}

	@Test
	public void testReportParameters() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("DUMMY_DS_NUMBER_RECORDS", "2");
		node.setParam("CHECK_PARAMETERS", true);
		node.setParam("LIST_PARAMETERS", true);
		addReportParam(node, "text", "\"abc\"", "NoConversion", false);
		addReportParam(node, "number", "\"42\"", "Int", false);
		addReportParam(node, "day", "\"2026-12-19\"", "Date", false);
		addReportParam(node, "list", "\"1|2|3\"", "Int", true);
		String text = pdfText(run(node));
		String expected = "text=abc number=42 day=19.12.2026 list=[1, 2, 3]";
		assertEquals(text, 2, text.split(java.util.regex.Pattern.quote(expected), -1).length - 1);
	}

	@Test
	public void testCheckParametersFindsWrongParameters() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("CHECK_PARAMETERS", true);
		addReportParam(node, "txet", "\"abc\"", "NoConversion", false);
		addReportParam(node, "number", "\"42\"", "NoConversion", false);
		String message = runFails(createJob(node)).getMessage();
		assertTrue(message, message.contains("txet: Not found in report"));
		assertTrue(message, message.contains("number: Input type"));
		assertTrue(message, message.contains("day: Is missing"));
	}

	@Test
	public void testOnlyCompile() throws Exception {
		FakeNode node = createNode(employeesReport());
		node.setParam("ONLY_COMPILE", true);
		ReportJob job = run(node);
		assertTrue(Files.exists(reportDir.resolve("employees_csv.jasper")));
		assertEquals(0, outputDir.toFile().list().length);
		assertNull(result(job, "OUTPUT_FILE"));
		assertEquals(true, result(job, "REPORT_FINISHED_SUCCESSFULLY"));
	}

	/**
	 * The sub report is compiled as well. References to .jrxml files are changed to .jasper
	 * in the report file, the unchanged file is kept as .original.
	 */
	@Test
	public void testSubreport() throws Exception {
		checkSubreport(MAIN_REPORT.replace("language=", "sectionType=\"Band\" language="));
	}

	/**
	 * Jaspersoft Studio 7 can leave out the attribute sectionType, getSectionType() is null then.
	 */
	@Test
	public void testSubreportWithoutSectionType() throws Exception {
		checkSubreport(MAIN_REPORT);
	}

	private void checkSubreport(String mainReport) throws Exception {
		Path main = write("main.jrxml", mainReport);
		write("sub.jrxml", PARAM_REPORT);
		String text = pdfText(run(createDummyNode(main)));
		assertTrue(text, text.contains("text=null"));
		assertTrue(Files.exists(reportDir.resolve("sub.jasper")));
		assertTrue(Files.readString(main).contains("sub.jasper"));
		assertTrue(Files.readString(reportDir.resolve("main.jrxml.original")).contains("sub.jrxml"));
	}

	/** Main report with the sub report path as expression */
	private Path mainReport(String expression) throws Exception {
		return write("main.jrxml", MAIN_REPORT.replace("\"sub.jrxml\"", expression)
				.replace("<detail>", "<parameter name=\"sub\" class=\"java.lang.String\"/><detail>"));
	}

	private static String labeled(String label) {
		return PARAM_REPORT.replace("\"text=\"", "\"" + label + "=\"");
	}

	private String runDynamic(String expression, Object value) throws Exception {
		FakeNode node = createDummyNode(mainReport(expression));
		node.setParam("DUMMY_DS_NUMBER_RECORDS", "2");
		addReportParam(node, "sub", literal(value), "NoConversion", false);
		return pdfText(run(node));
	}

	/**
	 * The path is only known when the report is filled, the sub report is in another folder.
	 */
	@Test
	public void testSubreportPathFromParameter() throws Exception {
		Path other = folder.newFolder("other").toPath();
		Files.writeString(other.resolve("sub.jrxml"), labeled("first"));
		assertTrue(runDynamic("$P{sub}", other.resolve("sub.jasper")).contains("first=null"));
		assertTrue(Files.exists(other.resolve("sub.jasper")));
		// a changed sub report is compiled again
		Files.writeString(other.resolve("sub.jrxml"), labeled("second"));
		other.resolve("sub.jrxml").toFile().setLastModified(System.currentTimeMillis() + 5000);
		assertTrue(runDynamic("$P{sub}", other.resolve("sub.jrxml")).contains("second=null"));
	}

	@Test
	public void testSubreportFolderFromParameter() throws Exception {
		Path other = folder.newFolder("other").toPath();
		Files.writeString(other.resolve("sub.jrxml"), labeled("other"));
		assertTrue(runDynamic("$P{sub} + \"/sub.jasper\"", other).contains("other=null"));
	}

	/**
	 * A different sub report per record, relative to the folder of the main report.
	 */
	@Test
	public void testSubreportPathPerRecord() throws Exception {
		write("sub1.jrxml", labeled("one"));
		write("sub2.jrxml", labeled("two"));
		String text = runDynamic("\"sub\" + $V{REPORT_COUNT} + \".jasper\"", "");
		assertTrue(text, text.contains("one=null") && text.contains("two=null"));
	}

	/**
	 * Only the compiled file exists.
	 */
	@Test
	public void testSubreportPathWithoutJrxml() throws Exception {
		Path jrxml = write("sub.jrxml", labeled("compiled"));
		JasperCompileManager.compileReportToFile(jrxml.toString(), reportDir.resolve("sub.jasper").toString());
		Files.delete(jrxml);
		assertTrue(runDynamic("$P{sub}", reportDir.resolve("sub.jasper")).contains("compiled=null"));
	}

	@Test
	public void testSubreportErrors() throws Exception {
		write("sub.jrxml", labeled("x").replace("$P{number}", "$P{unknown}"));
		for (String[] test : new String[][] { { "sub.jasper", "unknown" }, { "missing.jasper", "missing.jasper" } }) {
			FakeNode node = createDummyNode(mainReport("$P{sub}"));
			addReportParam(node, "sub", literal(test[0]), "NoConversion", false);
			String message = String.valueOf(runFails(createJob(node)).getMessage());
			assertTrue(message, message.contains(test[1]));
		}
	}

	/** The parts of a book have no data source here, so the text is printed in the title instead of the detail */
	private static String titleOnly(String report) {
		return report.replaceAll("<detail>\\s*<band height=\"30\">", "<title height=\"30\">")
				.replaceAll("</band>\\s*</detail>", "</title>");
	}

	/**
	 * Report book: the parts are sub reports.
	 */
	@Test
	public void testReportBook() throws Exception {
		Path book = write("book.jrxml", """
				<jasperReport name="book" language="java" sectionType="Part" pageWidth="595" pageHeight="842" columnWidth="555" leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20">
					<parameter name="sub" class="java.lang.String"/>
					<detail>
						<part>
							<component kind="subreportPart"><expression><![CDATA["sub1.jasper"]]></expression></component>
						</part>
						<part>
							<component kind="subreportPart"><expression><![CDATA[$P{sub}]]></expression></component>
						</part>
					</detail>
				</jasperReport>
				""");
		write("sub1.jrxml", titleOnly(labeled("one")));
		write("sub2.jrxml", titleOnly(labeled("two")));
		FakeNode node = createDummyNode(book);
		addReportParam(node, "sub", "\"sub2.jasper\"", "NoConversion", false);
		String text = pdfText(run(node));
		assertTrue(text, text.contains("one=null") && text.contains("two=null"));
	}

	@Test
	public void testPdfOptions() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("PDF_TITLE", "\"My title\"");
		node.setParam("PDF_VERSION", "6");
		try (PDDocument document = Loader.loadPDF(new File((String) result(run(node), "OUTPUT_FILE")))) {
			assertEquals("My title", document.getDocumentInformation().getTitle());
			assertEquals("TIBCO JasperReports and Talend | Job: report_job", document.getDocumentInformation().getCreator());
			assertEquals(1.6f, document.getVersion(), 0.001f);
		}
	}

	@Test
	public void testPdfEncryption() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("PDF_IS_ENCRYPTED", true);
		node.setParam("PDF_PASSWORD", "\"secret\"");
		File file = new File((String) result(run(node), "OUTPUT_FILE"));
		try (PDDocument document = Loader.loadPDF(file)) {
			fail("The document must need a password");
		} catch (InvalidPasswordException e) {
			// expected
		}
		try (PDDocument document = Loader.loadPDF(file, "secret")) {
			assertTrue(document.isEncrypted());
		}
	}

	@Test
	public void testTimestampInFileName() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("SEQUENTIAL_FILENAMES", true);
		String name = new File((String) result(run(node), "OUTPUT_FILE")).getName();
		assertTrue(name, name.matches("out_\\d{8}_\\d{6}\\.pdf"));
	}

	/**
	 * A new file is written, an existing file stays unchanged and the job fails.
	 */
	@Test
	public void testDoNotOverwrite() throws Exception {
		Path report = write("params.jrxml", PARAM_REPORT);
		for (String type : new String[] { "PDF", "XLSX", "HTML", "CSV" }) {
			FakeNode node = createDummyNode(report);
			node.setParam("OUTPUT_TYPE", type);
			node.setParam("OVERWRITE_FILES", false);
			File file = new File((String) result(run(node), "OUTPUT_FILE"));
			byte[] content = Files.readAllBytes(file.toPath());
			assertTrue(type, content.length > 0);
			String message = runFails(createJob(node)).getMessage();
			assertTrue(message, message.contains("already exists"));
			assertArrayEquals(type, content, Files.readAllBytes(file.toPath()));
		}
	}

	@Test
	public void testCreateDirectories() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("OUTPUT_DIR", literal(outputDir.resolve("a/b")));
		run(node);
		assertTrue(Files.exists(outputDir.resolve("a/b/out.pdf")));
	}

	@Test
	public void testDoNotCreateDirectories() throws Exception {
		FakeNode node = createDummyNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("OUTPUT_DIR", literal(outputDir.resolve("a/b")));
		node.setParam("CREATE_DIRS", false);
		String message = runFails(createJob(node)).getMessage();
		assertTrue(message, message.contains("does not exist"));
		assertFalse(Files.exists(outputDir.resolve("a")));
		// an existing directory is used
		Files.createDirectories(outputDir.resolve("a/b"));
		run(node);
		assertTrue(Files.exists(outputDir.resolve("a/b/out.pdf")));
	}

	/**
	 * Without Die On Error the job continues and the return values show the error.
	 */
	@Test
	public void testErrorWithoutDieOnError() throws Exception {
		FakeNode node = createNode(write("params.jrxml", PARAM_REPORT));
		node.setParam("CONNECTION", "tDBConnection_1"); // not in the globalMap
		node.setParam("DIE_ON_ERROR", false);
		ReportJob job = run(node);
		assertEquals(false, result(job, "REPORT_FINISHED_SUCCESSFULLY"));
		assertNotNull(result(job, "ERROR_MESSAGE"));
		assertNull(result(job, "OUTPUT_FILE"));
	}

	@Test
	public void testDieOnError() throws Exception {
		ReportJob job = createJob(createDummyNode(reportDir.resolve("missing.jrxml")));
		String message = runFails(job).getMessage();
		assertTrue(message, message.contains("does not exists"));
		assertEquals(false, result(job, "REPORT_FINISHED_SUCCESSFULLY"));
	}

}
