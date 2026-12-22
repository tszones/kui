@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.kui.examples.web

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js
import org.w3c.dom.Element

/**
 * Works around a bug of Compose 1.13 for the web: in Chrome and Safari, what is typed after a line break at the end of the text
 * ends up before the line break. Compose types into a hidden editable element, where these browsers do not let anyone type after
 * the last line break, so they report the position before it. They still know where Compose put the caret; this passes that on.
 *
 * Call it when the viewport in [host] exists.
 */
// language=JavaScript
internal fun typeAfterLastLineBreak(host: Element): Unit = js(
    """{
        // Chrome does not tell listeners outside the shadow root where the text goes.
        const root = host.querySelector('compose-component').firstElementChild.shadowRoot;
        let composing = false;
        let shift = 0;
        let correction = null;
        root.addEventListener('compositionstart', () => { composing = false; }, true);
        root.addEventListener('beforeinput', (event) => {
            const [target] = event.getTargetRanges();
            correction = null;
            if (!target) return;
            // While an input method composes, the text of the element stays as the browser has it, and so does the difference.
            if (!event.isComposing || !composing) {
                const caret = getSelection().getComposedRanges?.({ shadowRoots: [root] })[0];
                const text = target.startContainer;
                const after = caret?.collapsed && target.collapsed && caret.startContainer === text && text.data?.endsWith('\n') && caret.startOffset === text.length;
                shift = after ? caret.startOffset - target.startOffset : 0;
            }
            composing = event.isComposing;
            if (shift === 0) return;
            const { startContainer, startOffset, endContainer, endOffset, collapsed } = target;
            if (!event.isComposing && event.inputType === 'insertText') correction = { node: startContainer, text: startContainer.data + event.data };
            event.getTargetRanges = () => [{ startContainer, startOffset: startOffset + shift, endContainer, endOffset: endOffset + shift, collapsed }];
        }, true);
        // By now the browser has put the text before the line break. Compose repairs its element in the next frame, but the next
        // key may be faster.
        root.addEventListener('input', () => {
            if (correction === null) return;
            const { node, text } = correction;
            correction = null;
            node.data = text;
            getSelection().setBaseAndExtent(node, text.length, node, text.length);
        }, true);
    }""",
)
