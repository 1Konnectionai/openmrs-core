/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.util;

import org.junit.Test;
import org.openmrs.api.APIException;

/**
 * Tests {@link OpenmrsUtil#validateJavaVersion()}.
 * <p>
 * The version check no longer relies on the removed {@code org.springframework.core.JdkVersion},
 * so the behaviour is exercised through the package-private {@code validateJavaVersion(String)}
 * overload instead of mocking a static method with PowerMock.
 */
public class JavaVersionTest {
	
	/**
	 * @see org.openmrs.util.OpenmrsUtil#validateJavaVersion()
	 */
	@Test(expected = APIException.class)
	public void validateJavaVersion_shouldFailIfTheCurrentJVMVersionIsEarlierThanJava6() {
		OpenmrsUtil.validateJavaVersion("1.5.0_20");
	}
	
	/**
	 * @see org.openmrs.util.OpenmrsUtil#validateJavaVersion()
	 */
	@Test
	public void validateJavaVersion_shouldPassIfTheCurrentJVMVersionIsLaterThanJava5() {
		OpenmrsUtil.validateJavaVersion("1.8.0_25");
	}
}
