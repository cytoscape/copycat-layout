package org.cytoscape.copycatLayout.internal.task;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;

import org.cytoscape.application.CyApplicationManager;
import org.cytoscape.copycatLayout.internal.rest.CopycatLayoutResult;
import org.cytoscape.model.CyColumn;
import org.cytoscape.model.CyNetwork;
import org.cytoscape.model.CyNode;
import org.cytoscape.model.CyRow;
import org.cytoscape.model.CyTable;
import org.cytoscape.view.layout.CyLayoutAlgorithmManager;
import org.cytoscape.view.model.CyNetworkView;
import org.cytoscape.view.model.CyNetworkViewManager;
import org.cytoscape.view.model.View;
import org.cytoscape.view.presentation.property.BasicVisualLexicon;
import org.cytoscape.work.TaskIterator;
import org.cytoscape.work.TaskMonitor;
import org.cytoscape.work.json.JSONResult;
import org.junit.Before;
import org.junit.Test;

public class CopycatLayoutTaskTest {

	private CyNetworkView source;
	private CyNetworkView target;
	private View<CyNode> targetNode;
	private CopycatLayoutTask task;

	@Before
	public void setUp() {
		source = view("source", 1.0);
		target = view("target", 7.0);
		targetNode = target.getNodeViews().iterator().next();
		final CyNetworkViewManager viewManager = mock(CyNetworkViewManager.class);
		when(viewManager.getNetworkViewSet()).thenReturn(new LinkedHashSet<>(Arrays.asList(source, target)));
		final CyApplicationManager applicationManager = mock(CyApplicationManager.class);
		when(applicationManager.getCurrentNetworkView()).thenReturn(source);
		task = new CopycatLayoutTask(applicationManager, viewManager, mock(CyLayoutAlgorithmManager.class),
				new TaskIterator());
		task.sourceNetwork.setSelectedValue("source");
		task.targetNetwork.setSelectedValue("target");
	}

	/** A view with one node called "A" (number 5) at the given position. */
	private static CyNetworkView view(String name, double position) {
		final CyColumn nameColumn = column("name", String.class);
		final CyColumn numberColumn = column("number", Integer.class);
		final CyTable table = mock(CyTable.class);
		when(table.getColumns()).thenReturn(Arrays.asList(nameColumn, numberColumn));
		when(table.getColumn("name")).thenReturn(nameColumn);
		when(table.getColumn("number")).thenReturn(numberColumn);

		final CyNetwork network = mock(CyNetwork.class);
		when(network.getDefaultNodeTable()).thenReturn(table);
		final CyRow networkRow = mock(CyRow.class);
		when(networkRow.get(CyNetwork.NAME, String.class)).thenReturn(name);
		when(network.getRow(network)).thenReturn(networkRow);
		final CyNode node = mock(CyNode.class);
		final CyRow nodeRow = mock(CyRow.class);
		when(nodeRow.get("name", String.class)).thenReturn("A");
		when(nodeRow.get("number", Integer.class)).thenReturn(5);
		when(network.getRow(node)).thenReturn(nodeRow);

		@SuppressWarnings("unchecked")
		final View<CyNode> nodeView = mock(View.class);
		when(nodeView.getModel()).thenReturn(node);
		when(nodeView.getVisualProperty(any())).thenReturn(position);
		final CyNetworkView view = mock(CyNetworkView.class);
		when(view.getModel()).thenReturn(network);
		when(view.getNodeViews()).thenReturn(Collections.singletonList(nodeView));
		return view;
	}

	private static <T> CyColumn column(String name, Class<T> type) {
		final CyColumn column = mock(CyColumn.class);
		when(column.getName()).thenReturn(name);
		when(column.getType()).thenAnswer(i -> type);
		return column;
	}

	@Test
	public void matchingNodesGetTheSourcePosition() throws Exception {
		task.run(mock(TaskMonitor.class));
		verify(targetNode).setVisualProperty(BasicVisualLexicon.NODE_X_LOCATION, 1.0);
		assertEquals(1, task.getResults(CopycatLayoutResult.class).mappedNodeCount);
		assertEquals("{\"mappedNodeCount\":1,\"unmappedNodeCount\":0}", task.getResults(JSONResult.class).getJSON());
	}

	@Test
	public void differentColumnTypesFail() {
		task.targetColumn.setSelectedValue("number");
		assertFails("Source and target column must be the same type");
	}

	@Test
	public void theSameNetworkFails() {
		task.targetNetwork.setSelectedValue("source");
		assertFails("Source and target network must be different");
	}

	private void assertFails(String message) {
		try {
			task.run(mock(TaskMonitor.class));
			fail("the task should fail");
		} catch (Exception e) {
			assertEquals(message, e.getMessage());
		}
		assertNull(task.getResults(CopycatLayoutResult.class));
	}
}
