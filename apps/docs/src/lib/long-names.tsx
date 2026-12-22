import { cloneElement, Fragment, isValidElement, type ReactElement, type ReactNode } from "react";

/** Shorter words fit on a line of the contents. */
const SHORT = 16;

/**
 * Where the names of functions may wrap in a narrow column: between two names, else after a dot, and before a capital only when
 * a part is wider than the column. For that, the parts are boxes that wrap inside when they have a line of their own.
 */
export function wrapLongNames(node: ReactNode): ReactNode {
  if (typeof node === "string") {
    if (!node.split(" ").some((word) => word.length > SHORT)) return node;
    return node.split(/( )/).map((word, index) =>
      word.length <= SHORT
        ? word
        : word.split(/(?<=\.)(?=\w)/).map((part, at) => (
            <span key={`${index}.${at}`} className="inline-block max-w-full">
              {part.split(/(?<=[a-z\d])(?=[A-Z])/).map((piece, start) => (
                <Fragment key={start}>
                  {start > 0 && <wbr />}
                  {piece}
                </Fragment>
              ))}
            </span>
          )),
    );
  }
  if (Array.isArray(node)) return node.map((child, index) => <Fragment key={index}>{wrapLongNames(child)}</Fragment>);
  if (!isValidElement(node)) return node;
  const element = node as ReactElement<{ children?: ReactNode }>;
  return element.props.children === undefined ? element : cloneElement(element, undefined, wrapLongNames(element.props.children));
}
