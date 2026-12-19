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

import java.util.ArrayList;
import java.util.List;

import net.sf.jasperreports.engine.DefaultJasperReportsContext;
import net.sf.jasperreports.engine.JRRuntimeException;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.SimpleJasperReportsContext;
import net.sf.jasperreports.repo.ReportResource;
import net.sf.jasperreports.repo.RepositoryService;
import net.sf.jasperreports.repo.Resource;

/**
 * Context to fill a report. While filling, JasperReports asks the repository services for every
 * sub report with the evaluated path. The service of this context is asked first and
 * can compile the sub report, so the path can be any expression (parameter, field, variable ...).
 */
class SubreportContext extends SimpleJasperReportsContext {

	@FunctionalInterface
	interface SubreportLoader {

		/**
		 * @param location evaluated path of the sub report
		 * @return the compiled report or null to let JasperReports search for it
		 */
		JasperReport load(String location) throws Exception;

	}

	private final RepositoryService service;

	SubreportContext(SubreportLoader loader) {
		super(DefaultJasperReportsContext.getInstance());
		this.service = new SubreportRepositoryService(loader);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> List<T> getExtensions(Class<T> extensionType) {
		List<T> extensions = super.getExtensions(extensionType);
		if (RepositoryService.class.equals(extensionType)) {
			List<T> withService = new ArrayList<T>();
			withService.add((T) service);
			if (extensions != null) {
				withService.addAll(extensions);
			}
			return withService;
		}
		return extensions;
	}

	private static class SubreportRepositoryService implements RepositoryService {

		private final SubreportLoader loader;

		SubreportRepositoryService(SubreportLoader loader) {
			this.loader = loader;
		}

		@Override
		public Resource getResource(String uri) {
			return null;
		}

		@Override
		public void saveResource(String uri, Resource resource) {
			throw new UnsupportedOperationException("Resources cannot be saved");
		}

		@Override
		public <K extends Resource> K getResource(String uri, Class<K> resourceType) {
			if (uri == null || ReportResource.class.equals(resourceType) == false) {
				return null;
			}
			JasperReport report = null;
			try {
				report = loader.load(uri);
			} catch (Exception e) {
				throw new JRRuntimeException("Compile sub report " + uri + " failed: " + e.getMessage(), e);
			}
			if (report == null) {
				return null;
			}
			ReportResource resource = new ReportResource();
			resource.setReport(report);
			return resourceType.cast(resource);
		}

	}

}
