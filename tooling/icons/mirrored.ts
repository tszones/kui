/**
 * Which icons flip in right-to-left layouts (`autoMirror` in Compose).
 *
 * The question for each icon: does left or right in it mean the start or the end of a line, a list,
 * or the screen? Then it flips. This follows the lists Material publishes
 * (https://m2.material.io/design/usability/bidirectionality.html and `Icons.AutoMirrored`), except
 * where the comments below say so.
 */
const flipped = {
  "Arrows sideways or diagonal. They mean back, forward, in, out, or the next level.": `
    arrow-big-left arrow-big-left-dash arrow-big-right arrow-big-right-dash
    arrow-left arrow-left-from-line arrow-left-to-line arrow-right arrow-right-from-line arrow-right-to-line
    arrow-down-left arrow-down-right arrow-up-left arrow-up-right
    chevron-first chevron-last chevron-left chevron-right chevrons-left chevrons-right
    circle-arrow-left circle-arrow-right circle-chevron-left circle-chevron-right circle-chevrons-left circle-chevrons-right
    circle-arrow-down-left-exit circle-arrow-down-right-exit circle-arrow-up-left-exit circle-arrow-up-right-exit
    square-arrow-left square-arrow-left-enter square-arrow-left-exit
    square-arrow-right square-arrow-right-enter square-arrow-right-exit
    square-arrow-down-left square-arrow-down-left-enter square-arrow-down-left-exit
    square-arrow-down-right square-arrow-down-right-enter square-arrow-down-right-exit
    square-arrow-up-left square-arrow-up-left-enter square-arrow-up-left-exit
    square-arrow-up-right square-arrow-up-right-enter square-arrow-up-right-exit
    square-chevron-left square-chevron-right square-chevrons-left square-chevrons-right
    move-left move-right move-down-left move-down-right move-up-left move-up-right
    corner-down-left corner-down-right corner-left-down corner-left-up corner-right-down corner-right-up corner-up-left corner-up-right
    calendar-arrow-left calendar-arrow-right calendar-chevrons-left calendar-chevrons-right
    clock-arrow-left clock-arrow-right house-arrow-left house-arrow-right user-round-arrow-left
    layout-arrow-right route-arrow-right package-arrow-bend-up-left shield-arrow-right-enter
    stairs-arrow-down-left stairs-arrow-up-right`,
  "Actions drawn as such an arrow.": `
    delete external-link forward log-in log-out message-circle-reply message-square-reply message-square-share
    phone-forwarded phone-incoming phone-outgoing redo redo-2 redo-dot reply reply-all
    screen-share screen-share-off send send-horizontal undo undo-2 undo-dot
    file-input file-output file-symlink folder-input folder-output folder-symlink
    trending-down trending-up trending-up-down`,
  "Lists and lines of text, which begin at the start side.": `
    circle-list clipboard-list folder-tree layout-list
    list list-check list-checks list-chevrons-down-up list-chevrons-up-down list-clock list-collapse list-end
    list-indent-decrease list-indent-increase list-minus list-music list-plus list-restart
    list-sort-ascending list-sort-descending list-start list-todo list-tree list-video list-x list-x-corner
    logs square-list table-of-contents timeline
    text-align-end text-align-justify-end text-align-justify-start text-align-start text-quote text-wrap`,
  "Parts of a layout that swap sides together with the layout.": `
    align-end-vertical align-start-vertical
    align-horizontal-distribute-end align-horizontal-distribute-start align-horizontal-justify-end align-horizontal-justify-start
    between-horizontal-end between-horizontal-start columns-2-plus-left columns-2-plus-right
    diagram-flow-horizontal gallery-horizontal-end handle-bottom-right layout-panel-left
    panel-left panel-left-close panel-left-dashed panel-left-open
    panel-right panel-right-close panel-right-dashed panel-right-open
    panels-left-bottom panels-right-bottom panels-top-left toggle-left toggle-right`,
  "Sound, ratings, and people on the move, as in Material.": `
    volume volume-1 volume-2 volume-off volume-x star-half
    person-cycling person-running person-walking person-walking-cane person-walking-stick person-wheelchair-mobility`,
};

/** Has left or right in its name and still does not flip. */
const kept = {
  "The arrows point both ways.": `arrow-left-right arrow-right-left chevrons-left-right chevrons-left-right-ellipsis
    chevrons-right-left chevrons-right-left-offset panel-left-right-dashed`,
  "A real side: a mouse button, the edge or the corner of the object being edited.": `
    mouse-left mouse-right margin-left margin-right square-padding-left square-padding-right
    line-dot-left-horizontal line-dot-right-horizontal
    square-text-align-bottom-left square-text-align-bottom-right square-text-align-middle-left
    square-text-align-middle-right square-text-align-top-left square-text-align-top-right`,
  "The direction of writing itself.": "pilcrow-left pilcrow-right",
  "Digits are written from left to right everywhere.": "decimals-arrow-left decimals-arrow-right",
  "A flag or a shape, not a direction.": "flag-triangle-left flag-triangle-right triangle-right",
};

// Not flipped either, although one could think so:
// - `play`, `rewind`, `skip-forward`, and the other keys of a player: they show the direction of the tape.
// - Clocks, `history`, `refresh-cw`, `rotate-ccw`: clocks turn the same way everywhere.
// - `list-ordered`, `text-initial`, `terminal`, `code`, `arrow-down-a-z`: letters, digits, and code would be backwards.
// - `circle-question-mark`: Arabic turns the question mark around, Hebrew does not.
// - `search`, `pencil`: things held in the right hand.
// - `file-text`, `message-square-text`: they would no longer match `file` and `message-square` next to them.
// - Charts: the axes of `chart-line` would no longer match the chart next to it.

const words = (groups: Record<string, string>) => Object.values(groups).join(" ").trim().split(/\s+/);

/** Checks the lists against the icons, so that an update of Lucide cannot add an arrow unnoticed. */
export function mirroredIcons(names: Iterable<string>): Set<string> {
  const all = new Set(names);
  const flips = words(flipped);
  const known = [...flips, ...words(kept)];
  const twice = known.filter((name, index) => known.indexOf(name) !== index);
  const missing = known.filter((name) => !all.has(name));
  const undecided = [...all].filter((name) => /(^|-)(left|right)(-|$)/.test(name) && !known.includes(name));
  for (const [problem, found] of Object.entries({ "listed twice": twice, "not in Lucide": missing, undecided })) {
    if (found.length > 0) throw new Error(`tooling/icons/mirrored.ts, ${problem}: ${found.join(", ")}`);
  }
  return new Set(flips);
}
