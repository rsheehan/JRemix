package edu.fizz.remixd.editor;

import edu.fizz.remixd.libraries.Graphics;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/*
Both the RemixdApp and RemixEditorWindows are based on this.
 */
public abstract class RemixdBaseWindow extends JFrame {

    Popup docPopup;
    final JPanel docPanel = new JPanel();
    JTextArea docArea;
    protected Point popupScreenLocation = null;

    protected RemixdSwingWorker remixRunner;

    protected static final ArrayList<Graphics.AnimateFunction.AnimationBlock> animations = new ArrayList<>();
    private static final Lock animationLock = new ReentrantLock();
    private static final Condition animationFinished = animationLock.newCondition();

    public static void addAnimation(Graphics.AnimateFunction.AnimationBlock animation) {
        animations.add(animation);
    }

    public RemixdBaseWindow(String title, boolean darkTheme) {
        super(title);
        docArea = new JTextArea("Document goes here.");
        if (darkTheme)
            docArea.setForeground(Color.yellow);
        else
            docArea.setForeground(Color.blue);
        docPanel.add(docArea);
    }

    public void setDocAreaDark(boolean dark) {
        if (dark) {
            docArea.setBackground(Color.black);
            docArea.setForeground(Color.yellow);
        } else {
            docArea.setBackground(Color.white);
            docArea.setForeground(Color.blue);
        }
        SwingUtilities.updateComponentTreeUI(docPanel);
    }

    public abstract RemixdTextArea getTextArea();

    protected Point getPopupScreenLocation() {
        RemixdTextArea textArea = getTextArea();
        Point editorLocation = textArea.getLocationOnScreen();
        Point caretPoint = textArea.getCaretScreenLocation();
        return new Point(caretPoint.x + editorLocation.x, caretPoint.y + editorLocation.y + 16);
    }

    private Popup createFittingPopup(Component owner, Component contents, int x, int y) {
        Dimension size = contents.getPreferredSize();
        Rectangle windowBounds = this.getBounds();
        int windowBottom = windowBounds.y + windowBounds.height;
        if (y + size.height > windowBottom) {
            // y is below the text
            y = windowBottom - size.height - 30;
        }
        return PopupFactory.getSharedInstance().getPopup(owner, contents, x, y);
    }

    public void showDocText() {
        RemixdTextArea textArea = getTextArea();
        RemixdCompletions completionControl = textArea.completionControl;
        try {
            if (completionControl.noCompletions())
                popupScreenLocation = getPopupScreenLocation();
            int caretPos = textArea.getCaretPosition();
            int lineNumber = textArea.getCaretLineNumber();

            String docText = completionControl.completionHandling(caretPos, lineNumber);
            // the completionHandling will move the caret hence clearing popupScreenLocation
            if (docPopup != null)
                docPopup.hide();
            if (docText != null && !docText.isEmpty()) {
                docArea.setText(docText);
                docPopup = createFittingPopup(textArea, docPanel, popupScreenLocation.x, popupScreenLocation.y);
                docPopup.show();
            }
        } catch (BadLocationException ex) {
            System.out.println("Should not happen Window showDocText");
        }
    }

//    public abstract void showDocText();

    public abstract String getCurrentFileName();

    protected RunAction runAction;
    protected StopAction stopAction;

    protected class StopAction extends AbstractAction {

        protected StopAction() {
            super("Stop");
            int shortcutKey = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
            putValue(ACCELERATOR_KEY, KeyStroke.getKeyStroke(KeyEvent.VK_S, shortcutKey));
            setEnabled(false);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            remixRunner.cancel(true);
            stopAllAnimations();
            System.err.println("\nProgram cancelled.");
            setEnabled(false);
            runAction.setEnabled(true);
        }
    }

    private static void stopAllAnimations() {
        for (Graphics.AnimateFunction.AnimationBlock animationBlock : animations) {
            animationBlock.stopAnimation();
        }
    }

    public static boolean animationsStopped() {
        for (Graphics.AnimateFunction.AnimationBlock animationBlock : animations) {
            if (!animationBlock.isStopped())
                return false;
        }
        return true;
    }

    public static void indicateAnAnimationFinished() { // called from any animation in Graphics AnimationBlock
        animationLock.lock();
        try {
            animationFinished.signalAll();
        } finally {
            animationLock.unlock();
        }
    }

    public static void waitForProgramFinish() {
        animationLock.lock();
        try {
            while (!animationsStopped()) {
                animationFinished.await();
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            animationLock.unlock();
        }
    }
}
