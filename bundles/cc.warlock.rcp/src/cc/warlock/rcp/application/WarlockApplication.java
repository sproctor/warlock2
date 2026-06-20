/**
 * Warlock, the open-source cross-platform game client
 *  
 * Copyright 2008, Warlock LLC, and individual contributors as indicated
 * by the @authors tag. 
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
/*
 * Created on Dec 30, 2004
 */
package cc.warlock.rcp.application;

import java.util.Map;

import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.Platform;
import org.eclipse.equinox.app.IApplication;
import org.eclipse.equinox.app.IApplicationContext;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.osgi.service.datalocation.Location;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.application.IWorkbenchWindowConfigurer;

import cc.warlock.core.settings.WarlockPreferencesScope;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

/**
 * @author Marshall
 */
public class WarlockApplication implements IApplication, IAdaptable {
	private String startWithProfile = null;
	private static WarlockApplication _instance;
	private WarlockWorkbenchAdvisor advisor;
	
	public WarlockApplication ()
	{
		_instance = this;
	}
	
	public static WarlockApplication instance()
	{
		return _instance;
	}
	
	private void parseArguments (String[] arguments)
	{
		Options options = new Options();
		options.addOption("p", "profile", true, "The profile to start Warlock with");
		try {
			CommandLineParser parser = new DefaultParser();
			// stopAtNonOption=true: tolerate unrelated Eclipse args instead of failing.
			CommandLine result = parser.parse(options, arguments == null ? new String[0] : arguments, true);
			startWithProfile = result.getOptionValue("profile");
		} catch (ParseException e) {
			// Ignore malformed arguments and fall back to defaults.
			e.printStackTrace();
		}
	}
	
	@Override
	public Object start(IApplicationContext context) throws Exception {
		@SuppressWarnings("rawtypes")
		Map args = context.getArguments();
		String arguments[] = (String[]) args.get(IApplicationContext.APPLICATION_ARGS);
		
		parseArguments(arguments);
		
		Display display = PlatformUI.createDisplay();
		
		Location instanceLocation = Platform.getInstanceLocation();
		
		if (!instanceLocation.lock()) {
			MessageDialog.openError(new Shell(display), "Warlock 2", "Another instance of Warlock is currently running.");
			return EXIT_OK;
		}
		
		advisor = new WarlockWorkbenchAdvisor();
		int ret = PlatformUI.createAndRunWorkbench(display, advisor);
		
		//save configuration
		WarlockPreferencesScope.getInstance().flush();
		
		if (ret == PlatformUI.RETURN_RESTART)
			return EXIT_RESTART;
		
		return EXIT_OK;
	}
	
	@Override
	public void stop() {
		
	}

	public String getStartWithProfile() {
		return startWithProfile;
	}
	
	// This exists solely so that ScriptsWindowHandler can configure the
	// workbench window it creates.
	public IWorkbenchWindowConfigurer getWindowConfigurer(IWorkbenchWindow w) {
		return advisor.getWindowConfigurer(w);
	}

	// Generic getAdapter because this is used as a model for the CNF-based script view.
	@SuppressWarnings("unchecked")
	@Override
	public <T> T getAdapter(Class<T> adapter) {
		if (adapter.isInstance(this))
			return (T) this;
		else
			return null;
	}
}
