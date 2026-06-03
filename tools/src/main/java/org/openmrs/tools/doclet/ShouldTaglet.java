/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.tools.doclet;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.lang.model.element.Element;

import com.sun.source.doctree.DocTree;
import com.sun.source.doctree.TextTree;
import com.sun.source.doctree.UnknownBlockTagTree;

import jdk.javadoc.doclet.Taglet;

/**
 * Taglet for @should annotations.
 * <p>
 * Implemented against the {@code jdk.javadoc.doclet} API introduced in Java 9, which replaced the
 * legacy {@code com.sun.tools.doclets.Taglet} API removed in later JDKs.
 */
public class ShouldTaglet implements Taglet {
	
	private static final String NAME = "should";
	
	private static final String HEADER = "Expected Behaviour:";
	
	/**
	 * @should can be used in type, constructor, method and overview documentation, but not in field
	 *         or package documentation.
	 */
	@Override
	public Set<Location> getAllowedLocations() {
		return EnumSet.of(Location.TYPE, Location.CONSTRUCTOR, Location.METHOD, Location.OVERVIEW);
	}
	
	/**
	 * @return false since <code> @should</code> is not an inline tag.
	 */
	@Override
	public boolean isInlineTag() {
		return false;
	}
	
	/**
	 * Return the name of this custom tag.
	 */
	@Override
	public String getName() {
		return NAME;
	}
	
	/**
	 * Given a list of <code>DocTree</code>s representing this custom tag, return its string
	 * representation.
	 *
	 * @param tags the list of tags to format
	 * @param element the element the tags are attached to
	 */
	@Override
	public String toString(List<? extends DocTree> tags, Element element) {
		if (tags == null || tags.isEmpty()) {
			return "";
		}
		
		StringBuilder result = new StringBuilder();
		result.append("\n<DT><B>").append(HEADER).append("</B></DT>");
		for (DocTree tag : tags) {
			result.append("\n  <DD>Should ").append(text(tag)).append("</DD>");
		}
		return result.toString();
	}
	
	private String text(DocTree tag) {
		if (tag instanceof UnknownBlockTagTree) {
			StringBuilder content = new StringBuilder();
			for (DocTree part : ((UnknownBlockTagTree) tag).getContent()) {
				if (part instanceof TextTree) {
					content.append(((TextTree) part).getBody());
				} else {
					content.append(part.toString());
				}
			}
			return content.toString().trim();
		}
		return tag.toString().trim();
	}
}
