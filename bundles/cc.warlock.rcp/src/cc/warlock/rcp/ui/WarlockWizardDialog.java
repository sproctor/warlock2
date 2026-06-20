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
package cc.warlock.rcp.ui;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Shell;

public class WarlockWizardDialog extends WizardDialog {

	public WarlockWizardDialog (Shell shell, IWizard wizard)
	{
		super(shell, wizard);
	}

	public void finish ()
	{
		finishPressed();
	}

	/**
	 * On the final page there is no page to flip to, so the "Next" button can
	 * only ever be a disabled no-op there. Disabled buttons aren't always
	 * visually obvious, so hide "Next" entirely on the last page (the user
	 * connects with "Finish") and show it again on earlier pages.
	 */
	@Override
	public void updateButtons() {
		super.updateButtons();

		Button next = getButton(IDialogConstants.NEXT_ID);
		if (next == null || next.isDisposed()) {
			return;
		}

		IWizardPage page = getCurrentPage();
		boolean isLastPage = page != null && page.getNextPage() == null;

		next.setVisible(!isLastPage);
		Object layoutData = next.getLayoutData();
		if (layoutData instanceof GridData) {
			((GridData) layoutData).exclude = isLastPage;
		}
		next.getParent().layout(true);
	}
}
