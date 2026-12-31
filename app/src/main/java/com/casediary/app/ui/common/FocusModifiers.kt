package com.casediary.app.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager

private data object MoveFocusOnTabElement : ModifierNodeElement<MoveFocusOnTabNode>() {
    override fun create(): MoveFocusOnTabNode = MoveFocusOnTabNode()
    override fun update(node: MoveFocusOnTabNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "moveFocusOnTab"
    }
}

private class MoveFocusOnTabNode :
    Modifier.Node(),
    CompositionLocalConsumerModifierNode,
    KeyInputModifierNode {

    override fun onKeyEvent(event: KeyEvent): Boolean = false

    override fun onPreKeyEvent(event: KeyEvent): Boolean {
        if (
            event.type == KeyEventType.KeyDown &&
            event.key == Key.Tab &&
            !event.isAltPressed &&
            !event.isCtrlPressed &&
            !event.isMetaPressed
        ) {
            // Always resolve CompositionLocals from this node's window (works inside Dialogs too).
            currentValueOf(LocalInputModeManager).requestInputMode(InputMode.Keyboard)
            val direction = if (event.isShiftPressed) {
                FocusDirection.Previous
            } else {
                FocusDirection.Next
            }
            currentValueOf(LocalFocusManager).moveFocus(direction)
            return true
        }
        return false
    }
}

/**
 * Switches Compose into keyboard input mode and moves focus forward or backward on Tab so
 * multi-line text fields never trap external-keyboard navigation or emit literal tab characters.
 */
fun Modifier.moveFocusOnTab(): Modifier = then(MoveFocusOnTabElement)

/**
 * Dismisses modal dialogs when the user presses plain Escape on a hardware keyboard.
 */
fun Modifier.dismissOnEscape(onDismiss: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (
        event.type == KeyEventType.KeyDown &&
        event.key == Key.Escape &&
        !event.isAltPressed &&
        !event.isCtrlPressed &&
        !event.isMetaPressed &&
        !event.isShiftPressed
    ) {
        onDismiss()
        true
    } else {
        false
    }
}
