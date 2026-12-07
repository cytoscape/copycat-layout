package org.cytoscape.copycatLayout.internal.rest;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Parameters for passing to CopycatLayoutTask
 * 
 * @author brettjsettle
 *
 */
@Schema(title = "Copycat Layout Parameters", description = "Parameters for copying one layout onto another")
public class CopycatLayoutParameters extends CopycatWithViewSUIDsLayoutParameters {
	@Schema(description = "The SUID of the network view whose layout is being copied", requiredMode = Schema.RequiredMode.REQUIRED)
	public long sourceNetworkViewSUID;
	@Schema(description = "The SUID of the network view that is receiving the copied layout", requiredMode = Schema.RequiredMode.REQUIRED)
	public long targetNetworkViewSUID;
}