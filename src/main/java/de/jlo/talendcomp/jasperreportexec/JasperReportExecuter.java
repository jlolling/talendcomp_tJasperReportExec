/**
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.jlo.talendcomp.jasperreportexec;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.Writer;
import java.net.URL;
import java.sql.Connection;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.io.IOUtils;

import net.sf.jasperreports.crosstabs.JRCrosstab;
import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRAbstractExporter;
import net.sf.jasperreports.engine.JRBreak;
import net.sf.jasperreports.engine.JRComponentElement;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRElementGroup;
import net.sf.jasperreports.engine.JREllipse;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRExpression;
import net.sf.jasperreports.engine.JRFrame;
import net.sf.jasperreports.engine.JRGenericElement;
import net.sf.jasperreports.engine.JRGroup;
import net.sf.jasperreports.engine.JRImage;
import net.sf.jasperreports.engine.JRLine;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JRPart;
import net.sf.jasperreports.engine.JRRectangle;
import net.sf.jasperreports.engine.JRSection;
import net.sf.jasperreports.engine.JRStaticText;
import net.sf.jasperreports.engine.JRSubreport;
import net.sf.jasperreports.engine.JRTextField;
import net.sf.jasperreports.engine.JRVisitor;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRCsvDataSource;
import net.sf.jasperreports.engine.data.JRXmlDataSource;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.export.JRCsvExporter;
import net.sf.jasperreports.engine.export.JRRtfExporter;
import net.sf.jasperreports.engine.export.JRTextExporter;
import net.sf.jasperreports.engine.export.oasis.JROdsExporter;
import net.sf.jasperreports.engine.export.oasis.JROdtExporter;
import net.sf.jasperreports.engine.export.ooxml.JRDocxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRPptxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.engine.query.JRCsvQueryExecuterFactory;
import net.sf.jasperreports.engine.query.JRXPathQueryExecuterFactory;
import net.sf.jasperreports.engine.type.SectionTypeEnum;
import net.sf.jasperreports.engine.util.JRElementsVisitor;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.engine.util.JRSaver;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.export.AbstractXlsReportConfiguration;
import net.sf.jasperreports.export.HtmlExporterOutput;
import net.sf.jasperreports.export.SimpleCsvExporterConfiguration;
import net.sf.jasperreports.export.SimpleCsvReportConfiguration;
import net.sf.jasperreports.export.SimpleDocxExporterConfiguration;
import net.sf.jasperreports.export.SimpleDocxReportConfiguration;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterConfiguration;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;
import net.sf.jasperreports.export.SimpleOdsExporterConfiguration;
import net.sf.jasperreports.export.SimpleOdsReportConfiguration;
import net.sf.jasperreports.export.SimpleOdtExporterConfiguration;
import net.sf.jasperreports.export.SimpleOdtReportConfiguration;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePptxExporterConfiguration;
import net.sf.jasperreports.export.SimplePptxReportConfiguration;
import net.sf.jasperreports.export.SimpleRtfExporterConfiguration;
import net.sf.jasperreports.export.SimpleRtfReportConfiguration;
import net.sf.jasperreports.export.SimpleTextExporterConfiguration;
import net.sf.jasperreports.export.SimpleTextReportConfiguration;
import net.sf.jasperreports.export.SimpleWriterExporterOutput;
import net.sf.jasperreports.export.SimpleXlsExporterConfiguration;
import net.sf.jasperreports.export.SimpleXlsReportConfiguration;
import net.sf.jasperreports.export.SimpleXlsxExporterConfiguration;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import net.sf.jasperreports.export.WriterExporterOutput;
import net.sf.jasperreports.parts.subreport.SubreportPartComponent;
import net.sf.jasperreports.pdf.JRPdfExporter;
import net.sf.jasperreports.pdf.SimplePdfExporterConfiguration;
import net.sf.jasperreports.pdf.SimplePdfReportConfiguration;
import net.sf.jasperreports.pdf.type.PdfVersionEnum;
import net.sf.jasperreports.pdf.type.PdfaConformanceEnum;
import net.sf.jasperreports.poi.export.JRXlsExporter;

public class JasperReportExecuter {

	private static final HashMap<String, JasperReport> reportMap = new HashMap<String, JasperReport>();
	private static final HashMap<String, JasperDesign> designMap = new HashMap<String, JasperDesign>();
	private static final HashMap<String, Long> lastCompiledMap = new HashMap<String, Long>();
	private boolean useDesignCaching = false;
	private JasperReport mainJasperReport = null;
	private JasperPrint jasperPrint = null;
	private Connection dbConnection = null;
	private JRDataSource jrDataSource;
	private File mainJrxmlFile = null;
	private String outputDir = null;
	private String outputFileNameWithoutExt = null;
	private String outputFormat = null;
	private Map<String, Object> parameterMap = new HashMap<String, Object>();
	private SimpleDateFormat fileTimestampSDF = null;
	private String outputFile = null;
	private boolean overwriteFiles = true;
	private boolean createDirIfNecessary = true;
	private Boolean xlsDetectCellType = null;
	private Boolean xlsWhitePageBackground = null;
	private Boolean xlsOnePagePerSheet = null;
	private Boolean xlsIgnoreCellBackground = null;
	private Boolean xlsRemoveEmptySpaceBetweenRows = null;
	private Boolean xlsRemoveEmptySpaceBetweenColumns = null;
	private String xlsTemplateWorkbookFile = null;
	private boolean xlsKeepWorkbookTemplateSheets = false;
	private String pdfOwnerPassword = null; // will also used to let the
											// document be encrypted
	private String pdfUserPassword = null;
	private Boolean pdfEncrypted = null;
	private Boolean pdfEncryptionKey128Bit = null;
	private Boolean pdfCompressed = null;
	private Boolean pdfCreateBatchModeBookmarks = null;
	private Boolean pdfTagged = null;
	private String pdfAuthor = null;
	private String pdfCreator = null;
	private String pdfKeywords = null;
	private String pdfSubject = null;
	private String pdfTitle = null;
	private String pdfVersion = null;
	private PdfaConformanceEnum pdfaConformanceEnum = null;
	private String iccProfilePath = null;
	private String defaultPdfFontResourcePath = "net/sf/jasperreports/fonts/dejavu/DejaVuSans.ttf";
	private int numberReportPages = 0;
	private boolean fixLanguage = false;
	private String queryString = null;
	private List<JRParameter> listJRParameters = null;
	private boolean printJRParameters = false;
	private boolean replaceJrxmlRef = true;
	private static final Object lock = new Object();
	private ReportResourceClassLoader resourceClassLoader;
	private static final Pattern STRING_LITERAL = Pattern.compile("\"([^\"]*)\"");
	/** folders of the main report and all compiled sub reports */
	private final Set<File> reportDirs = new LinkedHashSet<File>();

	public JasperReportExecuter() {
		synchronized(lock) {
			if (resourceClassLoader == null) {
				resourceClassLoader = new ReportResourceClassLoader(new URL[0], this.getClass().getClassLoader());
				Thread.currentThread().setContextClassLoader(resourceClassLoader);
			}
		}
	}
	
	public String getOutputDir() {
		return outputDir;
	}

	public void setOutputDir(String outputDir) {
		if (outputDir == null || outputDir.isBlank()) {
			throw new IllegalArgumentException("Parameter outputDir cannot be null or empty");
		}
		this.outputDir = outputDir;
	}

	public String getOutputFormat() {
		return outputFormat;
	}

	public void setOutputFormat(String outputFormat) {
		if (outputFormat == null || outputFormat.isBlank()) {
			throw new IllegalArgumentException("Parameter outputFormat cannot be null or empty");
		}
		this.outputFormat = outputFormat;
	}

	public File getJrxmlFile() {
		return mainJrxmlFile;
	}

	public String getOutputFileNameWithoutExt() {
		return outputFileNameWithoutExt;
	}

	public void setFileTimestampPattern(String pattern) {
		if (pattern != null && pattern.isEmpty() == false) {
			fileTimestampSDF = new SimpleDateFormat(pattern);
		} else {
			fileTimestampSDF = null;
		}
	}

	public void setJrxmlFile(String file) {
		if (file != null && file.isBlank() == false) {
			mainJrxmlFile = new File(file);
			if (mainJrxmlFile.exists() == false) {
				throw new IllegalArgumentException("jrxml file: " + mainJrxmlFile.getAbsolutePath() + " does not exists or cannot be read");
			}
		} else {
			throw new IllegalArgumentException("jrxml file is needed!");
		}
	}
	
	private void retrieveJRParameter() throws Exception {
		if (mainJasperReport == null) {
			mainJasperReport = (JasperReport) JRLoader.loadObjectFromFile(getJasperFileName(mainJrxmlFile.getAbsolutePath()));
		}
		listJRParameters = new ArrayList<JRParameter>();
		JRParameter[] allReportParams = mainJasperReport.getParameters();
		for (JRParameter rp : allReportParams) {
			listJRParameters.add(rp);
		}
	}
	
	public void checkInputParameters() throws Exception {
		retrieveJRParameter();
		if (printJRParameters) {
			System.out.println("List report parameters (except system parameters):");
			boolean emptyList = true;
			for (JRParameter rp : listJRParameters) {
				if (rp.isSystemDefined() == false) {
					System.out.println(rp.getName() + ": type=" + rp.getValueClassName() + (rp.getNestedTypeName() != null ? ", nested type=" + rp.getNestedTypeName() : ""));
					emptyList = false;
				}
			}
			if (emptyList) {
				System.out.println("Report does not have any none-system parameters.");
			}
		}
		// check for wrong input parameters
		List<String> wrongInputParameters = new ArrayList<String>();
		for (Map.Entry<String, Object> inputParamEntry : parameterMap.entrySet()) {
			boolean wrongDataType = false;
			boolean notFound = true;
			JRParameter matchingReportParameter = null;
			for (JRParameter rp : listJRParameters) {
				// try to find the input parameters in the report
				if (rp.getName().equals(inputParamEntry.getKey())) {
					notFound = false;
					matchingReportParameter = rp;
					// check the data type
					if (inputParamEntry.getValue() != null) {
						if (rp.getValueClass().isAssignableFrom(inputParamEntry.getValue().getClass()) == false) {
							wrongDataType = true;
						}
					}
					break; // stop search for this input parameters
				}
			}
			if (notFound) {
				wrongInputParameters.add(inputParamEntry.getKey() + ": Not found in report (perhapse a typo?)");
			} else if (wrongDataType) {
				wrongInputParameters.add(inputParamEntry.getKey() + ": Input type:" + inputParamEntry.getValue().getClass() + " is not compatible to the report parameter type: " + matchingReportParameter.getValueClassName());
			}
		}
		// check if we miss some parameters
		List<String> missingInputParameters = new ArrayList<String>();
		for (JRParameter rp : listJRParameters) {
			if (rp.isForPrompting() && rp.isSystemDefined() == false) {
				boolean notFound = true;
				for (Map.Entry<String, Object> inputParamEntry : parameterMap.entrySet()) {
					if (rp.getName().equals(inputParamEntry.getKey())) {
						notFound = false;
						break;
					}
				}
				if (notFound) {
					missingInputParameters.add(rp.getName() + ": Is missing. Type: " + rp.getValueClassName());
				}
			}
		}
		StringBuilder message = new StringBuilder();
		if (wrongInputParameters.isEmpty() == false) {
			message.append("Input parameters does not match to the report parameters:\n");
			for (String s : wrongInputParameters) {
				message.append(s);
				message.append("\n");
			}
		}
		if (missingInputParameters.isEmpty() == false) {
			message.append("Missing input parameters:\n");
			for (String s : missingInputParameters) {
				message.append(s);
				message.append("\n");
			}
		}
		if (message.length() > 0) {
			throw new Exception(message.toString());
		}
	}

	/**
	 * set the output file with full path but without the extension of the
	 * target file file extensions will be added depending the output format
	 * 
	 * @param outputFileWithoutExt
	 */
	public void setOutputFileNameWithoutExt(String outputFileWithoutExt) {
		this.outputFileNameWithoutExt = outputFileWithoutExt;
	}

	private boolean needCompiling(String jrxmlFilePath) throws Exception {
		File jasperFile = new File(getJasperFileName(jrxmlFilePath));
		File f = new File(jrxmlFilePath);
		if (jasperFile.canRead()
				&& (f.lastModified() < jasperFile.lastModified())) {
			return false;
		} else {
			JasperReport jasperReport = reportMap.get(jrxmlFilePath);
			Long lastCompiledAt = lastCompiledMap.get(jrxmlFilePath);
			if (jasperReport != null && lastCompiledAt != null
					&& (f.lastModified() < lastCompiledAt)) {
				return false;
			} else {
				return true;
			}
		}
	}

	private void setupOutputFile(String extension) throws Exception {
		if (extension == null || extension.isBlank()) {
			throw new IllegalArgumentException("File extension cannot be null or empty");
		}
		if (outputFileNameWithoutExt == null) {
			throw new Exception("Option outputFileWithoutExt not set");
		}
		String finalOutputFileNameWithoutExt = outputFileNameWithoutExt;
		if (fileTimestampSDF != null) {
			finalOutputFileNameWithoutExt = outputFileNameWithoutExt + "_"
					+ fileTimestampSDF.format(new Date());
		}
		if (outputDir.endsWith("/")) {
			outputFile = outputDir + finalOutputFileNameWithoutExt + "." + extension;
		} else {
			outputFile = outputDir + "/" + finalOutputFileNameWithoutExt + "."
					+ extension;
		}
		File file = new File(outputFile);
		if (createDirIfNecessary) {
			Util.ensureParentExists(file);
		} else if (file.getParentFile().exists() == false) {
			throw new Exception("Output directory " + file.getParent() + " does not exist!");
		}
		// check here, because the exporter outputs create (and empty) the file immediately
		if (overwriteFiles == false && file.exists()) {
			throw new Exception("Output file " + outputFile
					+ " already exists!");
		}
	}

	public String getOutputFile() {
		return outputFile;
	}

	/**
	 * compiles the report and keep the compiled report in memory (static)
	 * 
	 * @throws Exception
	 *             if compiling fails
	 */
	public void compileReport() throws Exception {
		compileException = null;
		if (mainJrxmlFile == null) {
			throw new Exception("jrxmlFile not set");
		}
		if (mainJrxmlFile.canRead() == false) {
			throw new Exception("jrxmlFile " + mainJrxmlFile.getAbsolutePath()
					+ " cannot be read");
		}
		compileReport(mainJrxmlFile.getAbsolutePath(), true);
		if (compileException != null) {
			throw compileException;
		}
		mainJasperReport = reportMap.get(mainJrxmlFile.getAbsolutePath());
	}

	private Exception compileException = null;
	
	private JasperDesign retrieveJasperDesign(File jrxmlFile) throws Exception {
		JRXmlLoader loader = new JRXmlLoader(DefaultJasperReportsContext.getInstance());
		
		if (jrxmlFile.getName().toLowerCase().endsWith(".jasper")) {
			jrxmlFile = new File(jrxmlFile.getAbsolutePath().replace(".jasper", ".jrxml"));
		}
		if (jrxmlFile.exists() == false) {
			throw new Exception("jrxml file: " + jrxmlFile.getAbsolutePath() + " does not exist.");
		}
		JasperDesign jasperDesign = null;
		synchronized(designMap) {
			jasperDesign = designMap.get(jrxmlFile.getAbsolutePath());
			if (jasperDesign == null) {
				if (replaceJrxmlRef) {
					try (FileInputStream jrxmlFileInputStream = new FileInputStream(jrxmlFile)) {
						String jrxmlContent = IOUtils.toString(jrxmlFileInputStream, "UTF-8");
						if (jrxmlContent.contains(".jrxml")) {
							// jrxml reference detected
							jrxmlContent = jrxmlContent.replace(".jrxml", ".jasper");
							jrxmlFile.renameTo(new File(jrxmlFile.getAbsolutePath()+".original"));
							Writer out = new FileWriter(jrxmlFile.getAbsolutePath());
							try {
								IOUtils.write(jrxmlContent.getBytes(), out, "UTF-8");
							} finally {
								out.flush();
								out.close();
							}
						}
					}
				}
				try (FileInputStream fis = new FileInputStream(jrxmlFile)) {
					jasperDesign = loader.loadXML(fis);
					if (fixLanguage) {
						jasperDesign.setLanguage(JasperReport.LANGUAGE_JAVA);
					}
					if (useDesignCaching) {
						designMap.put(jrxmlFile.getAbsolutePath(), jasperDesign);
					}
				}
			}
		}
		return jasperDesign;
	}

	private void compileReport(String jrxmlFilePath, boolean isMainReport) throws Exception {
		File baseDir = new File(jrxmlFilePath).getParentFile();
		try {
			addPathToClasspath(baseDir);
			reportDirs.add(baseDir);
		} catch (Exception e) {
			String message = "Failed to add dir: " + baseDir.getAbsolutePath()
					+ " to classpath. Message: " + e.getMessage();
			throw new Exception(message, e);
		}
		final File currentJrxmlFile = new File(jrxmlFilePath);
		JasperReport compiledJasperReport = null;
		String jasperFile = jrxmlFilePath.replace(".jrxml", ".jasper");
		if (needCompiling(jrxmlFilePath)) {
			// iterate through the report and find the sub reports and compile
			// them if needed
			// Compile sub reports
			JasperDesign jasperDesign = null;
			try {
				jasperDesign = retrieveJasperDesign(currentJrxmlFile);
			} catch (Exception e) {
				compileException = e;
				return;
			}
			try {
				compiledJasperReport = JasperCompileManager.compileReport(jasperDesign);
				System.out.println("Save jasper file " + jasperFile);
				JRSaver.saveObject(compiledJasperReport, jasperFile);
			} catch (JRException e) {
				compileException = e;
				return;
			}
			reportMap.put(jrxmlFilePath, compiledJasperReport);
			lastCompiledMap.put(jrxmlFilePath, System.currentTimeMillis());
		} else {
			synchronized(reportMap) {
				compiledJasperReport = reportMap.get(jrxmlFilePath);
				if (compiledJasperReport == null) {
					compiledJasperReport = (JasperReport) JRLoader.loadObjectFromFile(jasperFile);
					reportMap.put(jrxmlFilePath, compiledJasperReport);
				}
			}
		}
		if (isMainReport && compiledJasperReport.getQuery() != null) {
			queryString = compiledJasperReport.getQuery().getText();
		}
		// since JasperReports 7 the section type is null if the report does not declare it
		if (SectionTypeEnum.BAND == SectionTypeEnum.getValueOrDefault(compiledJasperReport.getSectionType())) {
			// this is a normal report
			// traverse through the report and gather the sub reports to compile them
			JRElementsVisitor.visitReport(compiledJasperReport, new JRVisitor() {
				
				@Override
				public void visitSubreport(JRSubreport subreport) {
					try {
						compileSubreport(subreport.getExpression(), currentJrxmlFile);
					} catch (Exception e) {
						compileException = e;
					}
				}

				@Override
				public void visitBreak(JRBreak breakElement) {}

				@Override
				public void visitCrosstab(JRCrosstab crosstab) {}

				@Override
				public void visitElementGroup(JRElementGroup elementGroup) {}

				@Override
				public void visitEllipse(JREllipse ellipse) {}

				@Override
				public void visitFrame(JRFrame frame) {}

				@Override
				public void visitImage(JRImage image) {}

				@Override
				public void visitLine(JRLine line) {}

				@Override
				public void visitRectangle(JRRectangle rectangle) {}

				@Override
				public void visitStaticText(JRStaticText staticText) {}

				@Override
				public void visitTextField(JRTextField textField) {}

				@Override
				public void visitComponentElement(JRComponentElement componentElement) {}

				@Override
				public void visitGenericElement(JRGenericElement element) {}
				
			});
		} else {
			// this is a book and a book does not have subreports but SubreportPartComponents
			JRSection detailSection = compiledJasperReport.getDetailSection();
			if (detailSection != null) {
				JRPart[] parts = detailSection.getParts();
				if (parts != null) {
					for (JRPart part : parts) {
						if (part.getComponent() instanceof SubreportPartComponent) {
							SubreportPartComponent sr = (SubreportPartComponent) part.getComponent();
							compileSubreport(sr.getExpression(), currentJrxmlFile);
						}
					}
				}
			}
			JRGroup[] groups = compiledJasperReport.getGroups();
			if (groups != null) {
				for (JRGroup g : groups) {
					JRSection groupHeader = g.getGroupHeaderSection();
					if (groupHeader != null) {
						JRPart[] parts = groupHeader.getParts();
						if (parts != null) {
							for (JRPart part : parts) {
								if (part.getComponent() instanceof SubreportPartComponent) {
									SubreportPartComponent sr = (SubreportPartComponent) part.getComponent();
									compileSubreport(sr.getExpression(), currentJrxmlFile);
								}
							}
						}
					}
					JRSection footerHeader = g.getGroupFooterSection();
					if (footerHeader != null) {
						JRPart[] parts = footerHeader.getParts();
						if (parts != null) {
							for (JRPart part : parts) {
								if (part.getComponent() instanceof SubreportPartComponent) {
									SubreportPartComponent sr = (SubreportPartComponent) part.getComponent();
									compileSubreport(sr.getExpression(), currentJrxmlFile);
								}
							}
						}
					}
				}
			}
		}
	}

	/**
	 * Compiles a sub report before the report is filled.
	 * If the path is not a plain text, the last text of the expression is taken as path
	 * and compiled if this file exists. All others are compiled in loadSubreport().
	 */
	private void compileSubreport(JRExpression expression, File parentJrxmlFile) throws Exception {
		if (expression == null || expression.getText() == null) {
			return;
		}
		String text = expression.getText().trim();
		String path = null;
		Matcher matcher = STRING_LITERAL.matcher(text);
		while (matcher.find()) {
			path = matcher.group(1).trim();
		}
		if (path == null || path.isEmpty()) {
			return;
		}
		path = path.replace(".jasper", ".jrxml");
		File file = new File(path);
		if (file.isAbsolute() == false) {
			file = new File(parentJrxmlFile.getParentFile(), path);
		}
		boolean isPlainText = STRING_LITERAL.matcher(text).matches();
		if (isPlainText || (path.endsWith(".jrxml") && file.isFile())) {
			compileReport(file.getPath(), false);
		}
	}

	/**
	 * Provides a sub report while the report is filled, compiles it if needed.
	 * @param location the evaluated path. If it is relative, the folders of all used reports are searched.
	 * @return the report or null if there is no jrxml file for it
	 */
	private JasperReport loadSubreport(String location) throws Exception {
		if (location.endsWith(".jasper") == false && location.endsWith(".jrxml") == false) {
			return null;
		}
		String path = location.substring(0, location.lastIndexOf('.')) + ".jrxml";
		File jrxmlFile = new File(path);
		if (jrxmlFile.isAbsolute() == false) {
			for (File dir : reportDirs) {
				jrxmlFile = new File(dir, path);
				if (jrxmlFile.isFile()) {
					break;
				}
			}
		}
		if (jrxmlFile.isFile() == false) {
			return null;
		}
		compileException = null;
		compileReport(jrxmlFile.getPath(), false);
		if (compileException != null) {
			throw compileException;
		}
		return reportMap.get(jrxmlFile.getPath());
	}

	private String getJasperFileName(String jrxmlFileName) throws Exception {
		int pos = jrxmlFileName.lastIndexOf('.');
		if (pos == -1) {
			throw new Exception("Invalid jrxml-file name (missing file extension): " + jrxmlFileName);
		}
		return jrxmlFileName.substring(0, pos) + ".jasper";
	}

	/**
	 * fills the compiled report with the data from the connection
	 * 
	 * @throws Exception
	 */
	public void fillReport() throws Exception {
		if (mainJasperReport == null) {
			mainJasperReport = (JasperReport)JRLoader.loadObjectFromFile(getJasperFileName(mainJrxmlFile.getAbsolutePath()));
		}
		// report compiled, sub reports with dynamic paths will be compiled while filling
		JasperFillManager fillManager = JasperFillManager.getInstance(new SubreportContext(this::loadSubreport));
		if (dbConnection != null) {
			if (dbConnection.isClosed()) {
				throw new Exception("Connection is closed!");
			}
			jasperPrint = fillManager.fill(mainJasperReport,
					parameterMap, dbConnection);
		} else if (jrDataSource != null) {
			jasperPrint = fillManager.fill(mainJasperReport,
					parameterMap, jrDataSource);
		} else {
			throw new Exception("No Connection or JRDataSource available to fill the report");
		}
		if (jasperPrint != null) {
			numberReportPages = jasperPrint.getPages().size();
		}
	}

	private void setupSpreadsheetConfiguration(AbstractXlsReportConfiguration reportConfiguration) {
		if (xlsDetectCellType != null) {
			reportConfiguration.setDetectCellType(xlsDetectCellType);
		}
		if (xlsIgnoreCellBackground != null) {
			reportConfiguration.setIgnoreCellBackground(xlsIgnoreCellBackground);
		}
		if (xlsOnePagePerSheet != null) {
			reportConfiguration.setOnePagePerSheet(xlsOnePagePerSheet);
		}
		if (xlsRemoveEmptySpaceBetweenColumns != null) {
			reportConfiguration.setRemoveEmptySpaceBetweenColumns(xlsRemoveEmptySpaceBetweenColumns);
		}
		if (xlsRemoveEmptySpaceBetweenRows != null) {
			reportConfiguration.setRemoveEmptySpaceBetweenRows(xlsRemoveEmptySpaceBetweenRows);
		}
		if (xlsWhitePageBackground != null) {
			reportConfiguration.setWhitePageBackground(xlsWhitePageBackground);
		}
	}
	
	private JRAbstractExporter<?, ?, ?, ?> createPdfExporter() throws Exception {
		setupOutputFile("pdf");
		JRPdfExporter exporter = new JRPdfExporter();
		SimplePdfExporterConfiguration exportConfiguration = new SimplePdfExporterConfiguration();
		if (pdfCompressed != null) {
			exportConfiguration.setCompressed(pdfCompressed);
		}
		if (pdfCreateBatchModeBookmarks != null) {
			exportConfiguration.setCreatingBatchModeBookmarks(pdfCreateBatchModeBookmarks);
		}
		if (pdfOwnerPassword != null) {
			exportConfiguration.setOwnerPassword(pdfOwnerPassword);
		}
		if (pdfUserPassword != null) {
			exportConfiguration.setUserPassword(pdfUserPassword);
		}
		if (pdfEncrypted != null) {
			exportConfiguration.setEncrypted(pdfEncrypted);
			if (pdfEncryptionKey128Bit != null) {
				exportConfiguration.set128BitKey(pdfEncryptionKey128Bit);
			}
		}
		if (pdfTagged != null) {
			exportConfiguration.setTagged(pdfTagged);
		} else {
			exportConfiguration.setTagged(false);
		}
		if (pdfAuthor != null) {
			exportConfiguration.setMetadataAuthor(pdfAuthor);
		}
		if (pdfCreator != null) {
			exportConfiguration.setMetadataCreator(pdfCreator);
		}
		if (pdfKeywords != null) {
			exportConfiguration.setMetadataKeywords(pdfKeywords);
		}
		if (pdfTitle != null) {
			exportConfiguration.setMetadataTitle(pdfTitle);
		}
		if (pdfSubject != null) {
			exportConfiguration.setMetadataSubject(pdfSubject);
		}
		if (pdfVersion != null) {
			exportConfiguration.setPdfVersion(PdfVersionEnum.getByName(pdfVersion));
		}
		if (pdfaConformanceEnum != null) {
			// setup the context to embed the PDF/A fonts
			DefaultJasperReportsContext.getInstance().setProperty("net.sf.jasperreports.default.pdf.font.name", defaultPdfFontResourcePath);
			DefaultJasperReportsContext.getInstance().setProperty("net.sf.jasperreports.default.pdf.embedded", "true");
			exportConfiguration.setPdfaConformance(pdfaConformanceEnum);
			if (iccProfilePath != null && iccProfilePath.trim().isEmpty() == false) {
				File iccProfileFile = new File(iccProfilePath);
				if (iccProfileFile.exists() == false) {
					throw new Exception("Configured ICC-profile file: " + iccProfileFile.getAbsolutePath() + " does not exist");
				}
				exportConfiguration.setIccProfilePath(iccProfilePath);
			}
		}
		exporter.setConfiguration(exportConfiguration);
		// report configuration
		SimplePdfReportConfiguration reportConfiguration = new SimplePdfReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		// output configuration
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createXlsExporter() throws Exception {
		setupOutputFile("xls");
		JRXlsExporter exporter = new JRXlsExporter();
		SimpleXlsExporterConfiguration exportConfiguration = new SimpleXlsExporterConfiguration();
		if (xlsTemplateWorkbookFile != null) {
			exportConfiguration.setWorkbookTemplate(xlsTemplateWorkbookFile);
			exportConfiguration.setKeepWorkbookTemplateSheets(xlsKeepWorkbookTemplateSheets);
		}
		exporter.setConfiguration(exportConfiguration);
		SimpleXlsReportConfiguration reportConfiguration = new SimpleXlsReportConfiguration();
		setupSpreadsheetConfiguration(reportConfiguration);
		exporter.setConfiguration(reportConfiguration);
		// output configuration
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createXlsxExporter() throws Exception {
		setupOutputFile("xlsx");
		JRXlsxExporter exporter = new JRXlsxExporter();
		SimpleXlsxExporterConfiguration exportConfiguration = new SimpleXlsxExporterConfiguration();
		if (xlsTemplateWorkbookFile != null) {
			exportConfiguration.setWorkbookTemplate(xlsTemplateWorkbookFile);
			exportConfiguration.setKeepWorkbookTemplateSheets(xlsKeepWorkbookTemplateSheets);
		}
		exporter.setConfiguration(exportConfiguration);
		SimpleXlsxReportConfiguration reportConfiguration = new SimpleXlsxReportConfiguration();
		setupSpreadsheetConfiguration(reportConfiguration);
		exporter.setConfiguration(reportConfiguration);
		// output configuration
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}
	
	private JRAbstractExporter<?, ?, ?, ?> createHtmlExporter() throws Exception {
		setupOutputFile("html");
		HtmlExporter exporter = new HtmlExporter();
		SimpleHtmlExporterConfiguration exportConfiguration = new SimpleHtmlExporterConfiguration();
		exporter.setConfiguration(exportConfiguration);
		SimpleHtmlReportConfiguration reportConfiguration = new SimpleHtmlReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		HtmlExporterOutput exporterOutput = new SimpleHtmlExporterOutput(outputFile, "UTF-8");
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createCsvExporter() throws Exception {
		setupOutputFile("csv");
		JRCsvExporter exporter = new JRCsvExporter();
		SimpleCsvExporterConfiguration exportConfiguration = new SimpleCsvExporterConfiguration();
		exportConfiguration.setFieldDelimiter("|");
		exportConfiguration.setRecordDelimiter("\n");
		exportConfiguration.setFieldEnclosure("\"");
		exportConfiguration.setForceFieldEnclosure(true);
		exporter.setConfiguration(exportConfiguration);
		SimpleCsvReportConfiguration reportConfiguration = new SimpleCsvReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		WriterExporterOutput exporterOutput = new SimpleWriterExporterOutput(outputFile, "UTF-8");
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createTxtExporter() throws Exception {
		setupOutputFile("txt");
		JRTextExporter exporter = new JRTextExporter();
		SimpleTextExporterConfiguration exportConfiguration = new SimpleTextExporterConfiguration();
		exportConfiguration.setLineSeparator("\n");
		exportConfiguration.setPageSeparator("\n\n");
		exporter.setConfiguration(exportConfiguration);
		SimpleTextReportConfiguration reportConfiguration = new SimpleTextReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		WriterExporterOutput exporterOutput = new SimpleWriterExporterOutput(outputFile, "UTF-8");
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}
	
	private JRAbstractExporter<?, ?, ?, ?> createPptxExporter() throws Exception {
		setupOutputFile("pptx");
		JRPptxExporter exporter = new JRPptxExporter();
		SimplePptxExporterConfiguration exportConfiguration = new SimplePptxExporterConfiguration();
		exporter.setConfiguration(exportConfiguration);
		SimplePptxReportConfiguration reportConfiguration = new SimplePptxReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}
	
	private JRAbstractExporter<?, ?, ?, ?> createOdsExporter() throws Exception {
		setupOutputFile("ods");
		JROdsExporter exporter = new JROdsExporter();
		SimpleOdsExporterConfiguration exportConfiguration = new SimpleOdsExporterConfiguration();
		if (xlsTemplateWorkbookFile != null) {
			exportConfiguration.setWorkbookTemplate(xlsTemplateWorkbookFile);
			exportConfiguration.setKeepWorkbookTemplateSheets(xlsKeepWorkbookTemplateSheets);
		}
		exporter.setConfiguration(exportConfiguration);
		SimpleOdsReportConfiguration reportConfiguration = new SimpleOdsReportConfiguration();
		setupSpreadsheetConfiguration(reportConfiguration);
		exporter.setConfiguration(reportConfiguration);
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}
	
	private JRAbstractExporter<?, ?, ?, ?> createOdtExporter() throws Exception {
		setupOutputFile("odt");
		JROdtExporter exporter = new JROdtExporter();
		SimpleOdtExporterConfiguration exportConfiguration = new SimpleOdtExporterConfiguration();
		exporter.setConfiguration(exportConfiguration);
		SimpleOdtReportConfiguration reportConfiguration = new SimpleOdtReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createRtfExporter() throws Exception {
		setupOutputFile("rtf");
		JRRtfExporter exporter = new JRRtfExporter();
		SimpleRtfExporterConfiguration exportConfiguration = new SimpleRtfExporterConfiguration();
		exporter.setConfiguration(exportConfiguration);
		SimpleRtfReportConfiguration reportConfiguration = new SimpleRtfReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		WriterExporterOutput exporterOutput = new SimpleWriterExporterOutput(outputFile, "UTF-8");
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}

	private JRAbstractExporter<?, ?, ?, ?> createDocxExporter() throws Exception {
		setupOutputFile("docx");
		JRDocxExporter exporter = new JRDocxExporter();
		SimpleDocxExporterConfiguration exportConfiguration = new SimpleDocxExporterConfiguration();
		exporter.setConfiguration(exportConfiguration);
		SimpleDocxReportConfiguration reportConfiguration = new SimpleDocxReportConfiguration();
		exporter.setConfiguration(reportConfiguration);
		SimpleOutputStreamExporterOutput exporterOutput = new SimpleOutputStreamExporterOutput(outputFile);
		exporter.setExporterOutput(exporterOutput);
		return exporter;
	}
	
	/**
	 * creates the output formats add the appropriated file extension to the
	 * file
	 * 
	 * @throws Exception
	 */
	public void exportReport() throws Exception {
		JRAbstractExporter<?, ?, ?, ?> exporter;
		if ("PDF".equalsIgnoreCase(outputFormat)) {
			exporter = createPdfExporter();
		} else if ("XLS".equalsIgnoreCase(outputFormat)) {
			exporter = createXlsExporter();
		} else if ("XLSX".equalsIgnoreCase(outputFormat)) {
			exporter = createXlsxExporter();
		} else if ("PPTX".equalsIgnoreCase(outputFormat)) {
			exporter = createPptxExporter();
		} else if ("ODS".equalsIgnoreCase(outputFormat)) {
			exporter = createOdsExporter();
		} else if ("RTF".equalsIgnoreCase(outputFormat)) {
			exporter = createRtfExporter();
		} else if ("HTML".equalsIgnoreCase(outputFormat)) {
			exporter = createHtmlExporter();
		} else if ("CSV".equalsIgnoreCase(outputFormat)) {
			exporter = createCsvExporter();
		} else if ("TXT".equalsIgnoreCase(outputFormat)) {
			exporter = createTxtExporter();
		} else if ("DOCX".equalsIgnoreCase(outputFormat)) {
			exporter = createDocxExporter();
		} else if ("ODT".equalsIgnoreCase(outputFormat)) {
			exporter = createOdtExporter();
		} else {
			throw new Exception(
					"exportReport failed: Unknown output file format:"
							+ outputFormat);
		}
		exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
		exporter.exportReport();
	}
	
	/**
	 * set a report parameter value
	 * 
	 * @param parameterName
	 * @param value
	 */
	public void setParameterValue(String parameterName, Object value) {
		if (parameterName != null) {
			parameterMap.put(parameterName, value);
		}
	}

	/**
	 * adds an value to a collection report parameter
	 * 
	 * @param parameterName
	 * @param value
	 */
	public void addValueToCollectionReportParameter(
			String parameterName,
			Object value) {
		@SuppressWarnings("unchecked")
		Collection<Object> list = (Collection<Object>) parameterMap
				.get(parameterName);
		if (list == null) {
			list = new ArrayList<Object>();
			parameterMap.put(parameterName, list);
		}
		list.add(value);
	}

	/**
	 * set the database connection for the report this connection will used as
	 * data source within the report
	 * 
	 * @param conn
	 */
	public void setConnection(Connection conn) {
		this.dbConnection = conn;
	}

	/**
	 * set the report parameter REPORT_LOCALE
	 * 
	 * @param locale
	 *            e.g. "de_DE" or "en_UK"
	 */
	public void setOutputLocale(String locale) {
		if (locale != null && locale.isEmpty() == false) {
			parameterMap.put("REPORT_LOCALE", Locale.forLanguageTag(locale.replace('_', '-')));
		}
	}

	/**
	 * set the values (a collection encoded as string) for a report parameter
	 * 
	 * @param parameterName
	 * @param valuesAsString
	 *            delimited values of the collection
	 * @param delimiter
	 *            delimiter to separate the values
	 * @param dataType
	 *            the data type of the parameter (the string values will be
	 *            converted into this type)
	 * @param pattern
	 *            date pattern
	 * @throws Exception
	 */
	public void setAndConvertParameterCollectionValues(
			String parameterName,
			String valuesAsString, 
			String delimiter, 
			String dataType,
			String pattern) throws Exception {
		parameterMap.put(parameterName, Util.convertToList(valuesAsString,
				dataType, delimiter, pattern));
	}

	/**
	 * set the value (as string) for a report parameter
	 * 
	 * @param parameterName
	 * @param valuesAsString
	 *            single value as string
	 * @param targetDataType
	 *            the data type of the parameter (the string values will be
	 *            converted into this type)
	 * @param pattern
	 *            date pattern
	 * @throws Exception
	 */
	public void setAndConvertParameterValue(
			String parameterName,
			Object value, 
			String targetDataType, 
			String pattern)
			throws Exception {
		parameterMap.put(parameterName,
				Util.convertToDatatype(value, targetDataType, pattern));
	}

	public Object getParameterValue(String parameterName) {
		return parameterMap.get(parameterName);
	}

	public Map<String, Object> getParameterMap() {
		return parameterMap;
	}

	public boolean isCreateDirIfNecessary() {
		return createDirIfNecessary;
	}

	public void setCreateDirIfNecessary(boolean createDirIfNecessary) {
		this.createDirIfNecessary = createDirIfNecessary;
	}

	public boolean isOverwriteFiles() {
		return overwriteFiles;
	}

	public void setOverwriteFiles(boolean overwriteFiles) {
		this.overwriteFiles = overwriteFiles;
	}

	public void setXlsDetectCellType(boolean xlsDetectCellType) {
		this.xlsDetectCellType = xlsDetectCellType;
	}

	public void setXlsWhitePageBackground(boolean xlsWhitePageBackground) {
		this.xlsWhitePageBackground = xlsWhitePageBackground;
	}

	public void setXlsOnePagePerSheet(boolean xlsOnePagePerSheet) {
		this.xlsOnePagePerSheet = xlsOnePagePerSheet;
	}

	public void setXlsIgnoreCellBackground(boolean xlsIgnoreCellBackground) {
		this.xlsIgnoreCellBackground = xlsIgnoreCellBackground;
	}

	public void setXlsRemoveEmptySpaceBetweenRows(
			boolean xlsRemoveEmptySpaceBetweenRows) {
		this.xlsRemoveEmptySpaceBetweenRows = xlsRemoveEmptySpaceBetweenRows;
	}

	public void setXlsRemoveEmptySpaceBetweenColumns(
			boolean xlsRemoveEmptySpaceBetweenColumns) {
		this.xlsRemoveEmptySpaceBetweenColumns = xlsRemoveEmptySpaceBetweenColumns;
	}

	public int getNumberReportPages() {
		return numberReportPages;
	}

	public void setPdfPassword(String pdfPassword) {
		this.pdfOwnerPassword = pdfPassword;
	}

	public void setPdfTagged(boolean pdfTagged) {
		this.pdfTagged = pdfTagged;
	}

	public void setPdfSubject(String pdfSubject) {
		this.pdfSubject = pdfSubject;
	}

	public void setPdfTitle(String pdfTitle) {
		this.pdfTitle = pdfTitle;
	}

	public void setPdfVersion(String pdfVersion) {
		this.pdfVersion = pdfVersion;
	}

	public void setPdfUserPassword(String pdfUserPassword) {
		this.pdfUserPassword = pdfUserPassword;
	}

	public void setPdfOwnerPassword(String pdfOwnerPassword) {
		this.pdfOwnerPassword = pdfOwnerPassword;
	}

	public void setPdfCreator(String pdfCreator) {
		this.pdfCreator = pdfCreator;
	}

	public void setPdfKeywords(String pdfKeywords) {
		this.pdfKeywords = pdfKeywords;
	}

	public void setPdfEncrypted(boolean pdfEncrypted) {
		this.pdfEncrypted = pdfEncrypted;
	}

	public void setPdfAuthor(String pdfAuthor) {
		this.pdfAuthor = pdfAuthor;
	}

	public void setPdfCompressed(boolean compressed) {
		this.pdfCompressed = compressed;
	}

	public void setPdfCreateBatchModeBookmarks(
			Boolean pdfCreateBatchModeBookmarks) {
		this.pdfCreateBatchModeBookmarks = pdfCreateBatchModeBookmarks;
	}

	public void setPdfEncryptionKey128Bit(Boolean pdfEncryptionKey128Bit) {
		this.pdfEncryptionKey128Bit = pdfEncryptionKey128Bit;
	}

	public boolean isFixLanguage() {
		return fixLanguage;
	}

	public void setFixLanguage(boolean fixLanguage) {
		this.fixLanguage = fixLanguage;
	}

	private void addPathToClasspath(File dir) throws Exception {		
		URL url = dir.toURI().toURL();
		resourceClassLoader.addURL(url);
	}
	
	/**
	 * set an dummy data source which returns always null values as much as needed
	 * @param numberRecords number of provided empty records
	 */
	public void setDummyDataSource(int numberRecords) {
		jrDataSource = new DummyDataSource(numberRecords);
	}
	
	/**
	 * Creates a CSV data source
	 * @param filePath the path to the data file
	 * @param charset charset of the file
	 * @param useCsvQuery use the CSV query language in the report
	 * @param datePattern pattern of the date/time values in case of null the default "yyyy-MM-dd HH:mm:ss" will be used 
	 * @param numberPattern pattern of the numbers in case of null the default "##0.###" will be used
	 * @param rowSeparator separator of the rows
	 * @param fieldDelimiter delimiter of the fields
	 * @param firstRowIsHeader if true the columns with detected from the header row
	 * @param fieldList String containing the fields separated by ; or the fieldDelimiter
	 * @throws Exception
	 */
	public void setCsvDataSource(String filePath, String charset, String datePattern, String numberPattern, String rowSeparator, String fieldDelimiter, boolean firstRowIsHeader, String fieldList) throws Exception {
		if (firstRowIsHeader == false && (fieldList == null || fieldList.trim().isEmpty())) {
			throw new Exception("Column detection by header is disabled but the given field list is null or empty!");
		}
		if (charset == null) {
			charset = "UTF-8";
		}
		if (datePattern == null || datePattern.trim().isEmpty()) {
			datePattern = "yyyy-MM-dd HH:mm:ss.SSS";
		}
		if (numberPattern == null || numberPattern.trim().isEmpty()) {
			numberPattern = "##0.###";
		}
		if (fieldDelimiter == null || fieldDelimiter.isEmpty()) { // do not trim because a TAB would also be trimmed
			fieldDelimiter = ";";
		}
		if (rowSeparator == null || rowSeparator.isBlank()) {
			rowSeparator = "\n";
		}
		File file = new File(filePath);
		if (file.canRead() == false) {
			throw new Exception("CSV File:" + file.getAbsolutePath() + " cannot be read or does not exist.");
		}
		JRCsvDataSource csvDs = new JRCsvDataSource(file, charset);
		csvDs.setDatePattern(datePattern);
		csvDs.setFieldDelimiter(fieldDelimiter.charAt(0));
		csvDs.setNumberPattern(numberPattern);
		csvDs.setRecordDelimiter(rowSeparator);
		if (firstRowIsHeader) {
			csvDs.setUseFirstRowAsHeader(firstRowIsHeader);
		} else {
			String[] columnNames = fieldList.split(Pattern.quote(fieldDelimiter));
			csvDs.setColumnNames(columnNames);
		}
		parameterMap.put(JRCsvQueryExecuterFactory.CSV_FILE, file);
		jrDataSource = csvDs;
	}
	
	/**
	 * must be called AFTER compileReport() !!
	 * @param filePath
	 * @param selectExpression
	 * @param datePattern
	 * @param numberPattern
	 * @throws Exception
	 */
	public void setXmlDataSource(String filePath, String selectExpression, String datePattern, String numberPattern) throws Exception {
		if (filePath == null || filePath.isBlank()) {
			throw new IllegalArgumentException("Parameter for XML file path cannot be null or empty");
		}
		File file = new File(filePath);
		if (file.canRead() == false) {
			throw new Exception("XML File:" + file.getAbsolutePath() + " cannot be read or does not exist.");
		}
		JRXmlDataSource xmlDs = null;
		if (selectExpression != null && selectExpression.isEmpty() == false) {
			xmlDs = new JRXmlDataSource(file, selectExpression, false);
		} else if (queryString != null && queryString.isEmpty() == false) {
			xmlDs = new JRXmlDataSource(file, queryString, false);
		} else {
			xmlDs = new JRXmlDataSource(file, false);
		}
		if (datePattern != null && datePattern.isEmpty() == false) {
			xmlDs.setDatePattern(datePattern);
		}
		if (numberPattern != null && numberPattern.isEmpty() == false) {
			xmlDs.setNumberPattern(numberPattern);
		}
		parameterMap.put(JRXPathQueryExecuterFactory.XML_FILE, file);
		parameterMap.put(JRXPathQueryExecuterFactory.PARAMETER_XML_DATA_DOCUMENT, new DocumentProxy(file));
		jrDataSource = xmlDs;
	}

	public String getXlsTemplateWorkbookFile() {
		return xlsTemplateWorkbookFile;
	}

	public void setXlsTemplateWorkbookFile(String xlsTemplateWorkbookFile) {
		this.xlsTemplateWorkbookFile = xlsTemplateWorkbookFile;
	}

	public boolean isXlsKeepWorkbookTemplateSheets() {
		return xlsKeepWorkbookTemplateSheets;
	}

	public void setXlsKeepWorkbookTemplateSheets(
			boolean xlsKeepWorkbookTemplateSheets) {
		this.xlsKeepWorkbookTemplateSheets = xlsKeepWorkbookTemplateSheets;
	}

	public String getQueryString() {
		return queryString;
	}

	public boolean isPrintJRParameters() {
		return printJRParameters;
	}

	public void setPrintJRParameters(boolean printJRParameters) {
		this.printJRParameters = printJRParameters;
	}

	public void setReportProperty(String propName, String value) {
		mainJasperReport.setProperty(propName, value);
	}

	public String getPdfaConformance() {
		if (pdfaConformanceEnum != null) {
			return pdfaConformanceEnum.getName();
		} else {
			return null;
		}
	}

	public void setPdfaConformance(String pdfaConformance) {
		this.pdfaConformanceEnum = null;
		if (pdfaConformance != null && pdfaConformance.trim().isEmpty() == false) {
			this.pdfaConformanceEnum = PdfaConformanceEnum.getByName(pdfaConformance);
			if (this.pdfaConformanceEnum == null) {
				throw new IllegalArgumentException("Invalid value for PDF/A conformance: " + pdfaConformance);
			}
		}
	}

	public String getIccProfilePath() {
		return iccProfilePath;
	}

	public void setIccProfilePath(String iccProfilePath) {
		if (iccProfilePath != null && iccProfilePath.trim().isEmpty() == false) {
			this.iccProfilePath = iccProfilePath;
		} else {
			this.iccProfilePath = null;
		}
	}

	public String getDefaultPdfFontResourcePath() {
		return defaultPdfFontResourcePath;
	}

	public void setDefaultPdfFontResourcePath(String defaultPdfFontPath) {
		if (defaultPdfFontPath != null && defaultPdfFontPath.trim().isEmpty() == false) {
			this.defaultPdfFontResourcePath = defaultPdfFontPath;
		}
	}

	public boolean isUseDesignCaching() {
		return useDesignCaching;
	}

	public void setUseDesignCaching(Boolean useDesignCaching) {
		if (useDesignCaching != null) {
			this.useDesignCaching = useDesignCaching.booleanValue();
		}
	}
	
}