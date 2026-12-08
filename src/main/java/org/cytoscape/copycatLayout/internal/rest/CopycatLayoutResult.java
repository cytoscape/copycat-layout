package org.cytoscape.copycatLayout.internal.rest;

import io.swagger.v3.oas.annotations.media.Schema;

public class CopycatLayoutResult {
	@Schema(description = "Number of successfully mapped nodes", requiredMode = Schema.RequiredMode.REQUIRED)
	public int mappedNodeCount;
	@Schema(description = "Number of unmapped nodes in the target network.", requiredMode = Schema.RequiredMode.REQUIRED)
	public int unmappedNodeCount;
}
