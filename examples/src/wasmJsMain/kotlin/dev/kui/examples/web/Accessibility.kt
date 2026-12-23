@file:OptIn(ExperimentalWasmJsInterop::class)

package dev.kui.examples.web

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js
import org.w3c.dom.Element

/**
 * Works around the accessibility DOM of Compose 1.13 for the web, which axe flags: the canvas has the invalid `generic` role,
 * a scroll container has `aria-orientation` without a role that allows it, and a heading has no `aria-level`. Call it after
 * the viewport in [host] is created; it waits for Compose to add the viewport if it has not yet.
 */
// language=JavaScript
internal fun fixPreviewAccessibility(host: Element): Unit = js(
    """{
        const attach = () => {
            const component = host.querySelector('compose-component');
            const root = component && component.firstElementChild && component.firstElementChild.shadowRoot;
            if (!root) return false;
            const fix = () => {
                const canvas = root.querySelector('canvas[role="generic"]');
                if (canvas) canvas.removeAttribute('role');
                for (const element of root.querySelectorAll('[aria-orientation]')) element.removeAttribute('aria-orientation');
                for (const heading of root.querySelectorAll('[role="heading"]:not([aria-level])')) heading.setAttribute('aria-level', '2');
            };
            fix();
            // Compose writes the accessibility tree again when it changes, including the attributes above.
            root.kuiAccessibilityObserver?.disconnect();
            root.kuiAccessibilityObserver = new MutationObserver(fix);
            root.kuiAccessibilityObserver.observe(root, {
                subtree: true,
                childList: true,
                attributes: true,
                attributeFilter: ['role', 'aria-orientation', 'aria-level'],
            });
            return true;
        };
        if (!attach()) {
            const hostObserver = new MutationObserver(() => {
                if (attach()) hostObserver.disconnect();
            });
            hostObserver.observe(host, { childList: true, subtree: true });
            let frames = 0;
            const retry = () => {
                if (attach()) return;
                if (host.isConnected && ++frames < 300) requestAnimationFrame(retry);
            };
            requestAnimationFrame(retry);
        }
    }""",
)
