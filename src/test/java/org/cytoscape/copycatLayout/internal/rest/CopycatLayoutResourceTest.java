package org.cytoscape.copycatLayout.internal.rest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.cytoscape.application.CyApplicationManager;
import org.cytoscape.ci.CIErrorFactory;
import org.cytoscape.ci.CIExceptionFactory;
import org.cytoscape.ci.model.CIError;
import org.cytoscape.copycatLayout.internal.task.CopycatLayoutTaskFactory;
import org.cytoscape.model.CyColumn;
import org.cytoscape.model.CyNetwork;
import org.cytoscape.model.CyNetworkManager;
import org.cytoscape.model.CyRow;
import org.cytoscape.model.CyTable;
import org.cytoscape.view.model.CyNetworkView;
import org.cytoscape.view.model.CyNetworkViewManager;
import org.cytoscape.work.FinishStatus;
import org.cytoscape.work.SynchronousTaskManager;
import org.cytoscape.work.TaskIterator;
import org.cytoscape.work.TaskObserver;
import org.cytoscape.work.util.ListSingleSelection;
import org.junit.Before;
import org.junit.Test;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import jakarta.ws.rs.core.Response;

public class CopycatLayoutResourceTest {

	private static final long SOURCE_SUID = 101L;
	private static final long TARGET_SUID = 202L;

	private final Map<CyNetwork, CyNetworkView> views = new HashMap<>();
	private CyNetworkView sourceView;
	private CyNetworkView targetView;
	private CyNetworkView currentView;
	private Map<String, Object> tunables;
	private CopycatLayoutResource resource;

	@Before
	public void setUp() {
		sourceView = view(SOURCE_SUID, "source network");
		targetView = view(TARGET_SUID, "target network");

		CyApplicationManager applicationManager = stub(CyApplicationManager.class,
				(method, args) -> method.equals("getCurrentNetworkView") ? currentView : null);
		CyNetworkManager networkManager = stub(CyNetworkManager.class,
				(method, args) -> method.equals("getNetworkSet") ? views.keySet() : null);
		CyNetworkViewManager viewManager = stub(CyNetworkViewManager.class, (method, args) -> method
				.equals("getNetworkViews") ? Collections.singletonList(views.get(args[0])) : null);
		SynchronousTaskManager<Object> taskManager = taskManager();
		CopycatLayoutTaskFactory taskFactory = new CopycatLayoutTaskFactory(applicationManager, viewManager, null) {
			@Override
			public TaskIterator createTaskIterator() {
				return new TaskIterator();
			}
		};

		CIErrorFactory errorFactory = stub(CIErrorFactory.class, (method, args) -> {
			CIError error = new CIError();
			error.type = (String) args[1];
			return error;
		});
		CIExceptionFactory exceptionFactory = stub(CIExceptionFactory.class, (method, args) -> {
			throw new RestError((Integer) args[0], ((CIError[]) args[args.length - 1])[0].type);
		});

		resource = new CopycatLayoutResource(applicationManager, taskManager, networkManager, viewManager, taskFactory,
				tracker(null), tracker(exceptionFactory), tracker(errorFactory));
	}

	@Test
	public void copiesFromTheSourceViewToTheTargetView() {
		assertCopied(call("101", "202"), "source network", "target network");
	}

	@Test
	public void acceptsCurrentAsTheSource() {
		currentView = sourceView;
		assertCopied(call("current", "202"), "source network", "target network");
	}

	@Test
	public void acceptsCurrentAsTheTarget() {
		currentView = targetView;
		assertCopied(call("101", "current"), "source network", "target network");
	}

	@Test
	public void reportsAnUnknownView() {
		assertError("999", "202", 404, CopycatLayoutResource.SOURCE_NETWORK_VIEW_NOT_FOUND);
		assertError("101", "999", 404, CopycatLayoutResource.TARGET_NETWORK_VIEW_NOT_FOUND);
	}

	@Test
	public void reportsAViewThatIsNotASuid() {
		assertError("abc", "202", 404, CopycatLayoutResource.SOURCE_NETWORK_VIEW_NOT_FOUND);
		assertError("101", "abc", 404, CopycatLayoutResource.TARGET_NETWORK_VIEW_NOT_FOUND);
	}

	@Test
	public void reportsAMissingCurrentView() {
		assertError("current", "202", 404, CopycatLayoutResource.SOURCE_NETWORK_VIEW_NOT_FOUND);
		assertError("101", "current", 404, CopycatLayoutResource.TARGET_NETWORK_VIEW_NOT_FOUND);
	}

	@Test
	public void reportsTheSameViewGivenTwice() {
		assertError("101", "101", 400, CopycatLayoutResource.TASK_EXECUTION_ERROR);
	}

	private Response call(String source, String target) {
		return resource.copyCurrentLayout(source, target, null);
	}

	private void assertCopied(Response response, String source, String target) {
		assertNotNull("the endpoint returned nothing", response);
		assertEquals(200, response.getStatus());
		assertEquals(source, selected("sourceNetwork"));
		assertEquals(target, selected("targetNetwork"));
	}

	private void assertError(String source, String target, int status, String code) {
		try {
			call(source, target);
		} catch (RestError e) {
			assertEquals(status, e.status);
			assertEquals("urn:cytoscape:ci:copycatLayout-app:v1:copycat-layout:" + code, e.type);
			assertNull("no layout should have run", tunables);
			return;
		}
		fail("No error for " + source + " and " + target);
	}

	private Object selected(String tunable) {
		return ((ListSingleSelection<?>) tunables.get(tunable)).getSelectedValue();
	}

	private CyNetworkView view(long suid, String name) {
		CyColumn column = stub(CyColumn.class, (method, args) -> method.equals("getType") ? String.class : null);
		CyTable table = stub(CyTable.class, (method, args) -> method.equals("getColumn") ? column : null);
		CyRow row = stub(CyRow.class, (method, args) -> method.equals("get") ? name : null);
		CyNetwork network = stub(CyNetwork.class, (method, args) -> {
			if (method.equals("getDefaultNodeTable"))
				return table;
			return method.equals("getRow") ? row : null;
		});
		CyNetworkView view = stub(CyNetworkView.class, (method, args) -> method.equals("getSUID") ? suid : null);
		views.put(network, view);
		return view;
	}

	@SuppressWarnings("unchecked")
	private SynchronousTaskManager<Object> taskManager() {
		return stub(SynchronousTaskManager.class, (method, args) -> {
			if (method.equals("setExecutionContext"))
				tunables = (Map<String, Object>) args[0];
			else if (method.equals("execute"))
				((TaskObserver) args[1]).allFinished(FinishStatus.getSucceeded());
			return null;
		});
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static ServiceTracker tracker(Object service) {
		BundleContext context = stub(BundleContext.class, (method, args) -> null);
		return new ServiceTracker(context, "service", null) {
			@Override
			public Object getService() {
				return service;
			}
		};
	}

	private interface Answer {
		Object to(String method, Object[] args);
	}

	private static <T> T stub(Class<T> type, Answer answer) {
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, (proxy, method, args) -> {
			switch (method.getName()) {
			case "hashCode":
				return System.identityHashCode(proxy);
			case "equals":
				return proxy == args[0];
			case "toString":
				return type.getSimpleName();
			default:
				return answer.to(method.getName(), args);
			}
		}));
	}

	@SuppressWarnings("serial")
	private static class RestError extends RuntimeException {
		private final int status;
		private final String type;

		RestError(int status, String type) {
			super(status + " " + type);
			this.status = status;
			this.type = type;
		}
	}
}
