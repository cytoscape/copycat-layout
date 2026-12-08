package org.cytoscape.copycatLayout.internal.rest;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Parameters for passing to CopycatLayoutTask
 * 
 * @author brettjsettle
 *
 */
@Schema(title = "Copycat Layout Parameters", description = "Parameters for copying one layout onto another")
public class CopycatWithViewSUIDsLayoutParameters {
	@Schema(description = "A node column used to copy nodes in the source network to nodes in the target network", example = "name")
	public String sourceColumn;
	@Schema(description = "A node column used to copy nodes in the target network to nodes in the source network", example = "name")
	public String targetColumn;
	@Schema(description = "Select unmapped nodes", example = "false")
	public boolean selectUnmapped;
	@Schema(description = "Layout unmapped nodes in a grid", example = "false")
	public boolean gridUnmapped;

	public CopycatWithViewSUIDsLayoutParameters() {
		sourceColumn = "name";
		targetColumn = "name";
		selectUnmapped = false;
		gridUnmapped = false;
	}
}