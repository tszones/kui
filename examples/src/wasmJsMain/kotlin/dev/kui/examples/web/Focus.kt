@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.kui.examples.web

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.js
import org.w3c.dom.Element

/**
 * Compose for web assumes that it has the page to itself: Tab goes around in circles inside the canvas, and the canvas takes
 * the browser's focus back when a text field closes. In a preview, Tab enters at the first control, Shift+Tab at the last, and
 * both leave at the end. Escape closes a dialog from everywhere in it.
 */
internal fun Modifier.tabLeavesPreview(host: Element): Modifier = composed {
    val focusManager = LocalFocusManager.current
    DisposableEffect(host) {
        val connection = connectFocus(
            host,
            onEnter = { backwards -> focusManager.moveFocus(if (backwards) FocusDirection.Previous else FocusDirection.Next) },
            onLeave = { focusManager.clearFocus(force = true) },
        )
        onDispose { disconnect(connection) }
    }
    focusProperties {
        onExit = {
            if (requestedFocusDirection == FocusDirection.Next || requestedFocusDirection == FocusDirection.Previous) {
                // On the canvas, Compose now reports the key as unused, and the browser moves on to the next element of the page.
                // In a text field the browser has been told to ignore Tab.
                leaveTextField(host, backwards = requestedFocusDirection == FocusDirection.Previous)
                cancelFocusChange()
            }
        }
    }.focusGroup()
}

/** Gives the preview the focus of the browser and moves to its `first` or `last` control, or with `none` leaves the focus in it as it is. */
internal fun Element.focusCanvas(control: String): Unit = focusCanvasOf(this, control)

// language=JavaScript
private fun connectFocus(host: Element, onEnter: (backwards: Boolean) -> Unit, onLeave: () -> Unit): JsAny = js(
    """{
        const component = host.querySelector('compose-component');
        const canvas = component.firstElementChild.shadowRoot.querySelector('canvas');
        const controller = new AbortController();
        const options = { signal: controller.signal };

        // Sends focus from after the canvas back to it, which only HTML inside Compose needs.
        component.querySelector(':scope > [tabindex="0"][aria-hidden]')?.remove();

        // Compose may move focus inside the preview but not pull it in from elsewhere.
        const inside = (element) => element !== null && element !== undefined && (host.contains(element) || element.getRootNode() === canvas.getRootNode());
        canvas.focus = (focusOptions) => {
            if (inside(document.activeElement)) HTMLElement.prototype.focus.call(canvas, focusOptions);
        };

        let pointer = false;
        canvas.addEventListener('pointerdown', () => { pointer = true; setTimeout(() => { pointer = false; }); }, options);
        canvas.addEventListener('focus', (event) => {
            const previous = event.relatedTarget;
            if (pointer || canvas.focusedAt === 'none' || inside(previous)) return;
            const isBefore = previous === null || (host.compareDocumentPosition(previous) & Node.DOCUMENT_POSITION_FOLLOWING) === 0;
            onEnter((canvas.focusedAt ?? (isBefore ? 'first' : 'last')) === 'last');
        }, options);
        host.addEventListener('focusout', (event) => {
            // Switching to another window keeps the focus inside the preview.
            if (inside(event.relatedTarget) || !document.hasFocus()) return;
            onLeave();
        }, options);
        // Compose closes popups with Escape, but does not hear it from a text field. In Firefox the copy of the event arrives here too.
        host.addEventListener('keydown', (event) => {
            if (event.key !== 'Escape' || !event.isTrusted || event.isComposing || canvas.getRootNode().activeElement === canvas) return;
            canvas.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', code: 'Escape', bubbles: true, cancelable: true }));
        }, options);
        return controller;
    }""",
)

private fun disconnect(connection: JsAny): Unit = js("connection.abort()")

/** Does what the browser does for Tab, unless the focus is on the canvas, where the browser does it. */
// language=JavaScript
private fun leaveTextField(host: Element, backwards: Boolean): Unit = js(
    """{
        const canvasOf = (component) => component.firstElementChild.shadowRoot.querySelector('canvas');
        const canvas = canvasOf(host.querySelector('compose-component'));
        if (canvas.getRootNode().activeElement === canvas) return;
        const side = backwards ? Node.DOCUMENT_POSITION_PRECEDING : Node.DOCUMENT_POSITION_FOLLOWING;
        const stops = [...document.querySelectorAll('a[href], button, input, select, textarea, summary, [tabindex], compose-component')].filter((element) =>
            !host.contains(element) && (host.compareDocumentPosition(element) & side) !== 0 &&
            (element.localName === 'compose-component' || element.tabIndex >= 0) &&
            !element.matches(':disabled, [inert] *') && element.checkVisibility({ visibilityProperty: true }));
        const next = backwards ? stops.at(-1) : stops[0];
        if (next) HTMLElement.prototype.focus.call(next.localName === 'compose-component' ? canvasOf(next) : next, { focusVisible: true });
    }""",
)

// language=JavaScript
private fun focusCanvasOf(host: Element, control: String): Unit = js(
    """{
        const canvas = host.querySelector('compose-component').firstElementChild.shadowRoot.querySelector('canvas');
        canvas.focusedAt = control;
        HTMLElement.prototype.focus.call(canvas, { preventScroll: true });
        canvas.focusedAt = undefined;
    }""",
)

/** What the browser tells the canvas about a click at [x] and [y] with the left (0) or the right (2) [button]. The page does not hear of it. */
internal fun Element.clickCanvas(x: Int, y: Int, button: Int, pointer: String): Unit = clickCanvasOf(this, x, y, button, pointer)

// language=JavaScript
private fun clickCanvasOf(host: Element, x: Int, y: Int, button: Int, pointer: String): Unit = js(
    """{
        const canvas = host.querySelector('compose-component').firstElementChild.shadowRoot.querySelector('canvas');
        const corner = canvas.getBoundingClientRect();
        // Without a view, WebKit gets offsetY wrong once the page is scrolled.
        const event = { view: window, clientX: corner.left + x, clientY: corner.top + y, pointerId: 1, pointerType: pointer, isPrimary: true, cancelable: true };
        for (const [type, changed, buttons] of [['pointerenter', -1, 0], ['pointerdown', button, button === 2 ? 2 : 1], ['pointerup', button, 0], ['pointerleave', -1, 0]]) {
            canvas.dispatchEvent(new PointerEvent(type, { ...event, button: changed, buttons }));
        }
    }""",
)

/** What the browser tells the canvas about a mouse that rests at [x] and [y]. */
internal fun Element.hoverCanvas(x: Int, y: Int): Unit = hoverCanvasOf(this, x, y)

// language=JavaScript
private fun hoverCanvasOf(host: Element, x: Int, y: Int): Unit = js(
    """{
        const canvas = host.querySelector('compose-component').firstElementChild.shadowRoot.querySelector('canvas');
        const corner = canvas.getBoundingClientRect();
        for (const type of ['pointerenter', 'pointermove']) {
            canvas.dispatchEvent(new PointerEvent(type, { view: window, clientX: corner.left + x, clientY: corner.top + y, pointerId: 1, pointerType: 'mouse', isPrimary: true, button: -1 }));
        }
    }""",
)

/** What the browser tells the canvas when the mouse goes away. */
internal fun Element.leaveCanvas(): Unit = leaveCanvasOf(this)

// language=JavaScript
private fun leaveCanvasOf(host: Element): Unit = js(
    """{
        const canvas = host.querySelector('compose-component').firstElementChild.shadowRoot.querySelector('canvas');
        const corner = canvas.getBoundingClientRect();
        canvas.dispatchEvent(new PointerEvent('pointerleave', { view: window, clientX: corner.left - 1, clientY: corner.top - 1, pointerId: 1, pointerType: 'mouse', isPrimary: true, button: -1 }));
    }""",
)
