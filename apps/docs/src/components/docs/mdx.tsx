import defaultComponents from "fumadocs-ui/mdx";
import type { MDXComponents } from "mdx/types";
import { type ComponentProps, Fragment, use } from "react";
import { CliSetup, CliStatus, Kui } from "./cli-setup";
import { CodeBlock, Pre } from "./code-block";
import { Command } from "./command";
import { ComponentGrid } from "./component-grid";
import { ComponentPreview } from "./component-preview";
import { GradleSetup, SupportedVersions, Versions } from "./gradle";
import { Installation } from "./installation";
import { InTable, ScrollTable } from "./scroll-table";
import { Screenshot } from "./screenshot";
import { ComponentSource } from "./source-files";
import { ColorTokens, MotionTokens, RadiusTokens, SpacingTokens, TypographyTokens } from "./tokens";

/** Up to this many characters fit on one line of a phone. */
const SHORT = 24;

/**
 * Short code such as `--dry-run` stays on one line. Longer code wraps at its spaces and after a dot or parenthesis, as in
 * `LocalKuiColors.current.card`, and anywhere only in a part that is too long itself.
 */
function InlineCode({ children, ...props }: ComponentProps<"code">) {
  const inTable = use(InTable);
  if (typeof children !== "string") return <code {...props}>{children}</code>;
  const parts = inTable ? partsForTable(children) : children.length > SHORT ? children.split(/(?<=[.(])(?=\w)|(?<= )(?=\S)/) : [children];
  return (
    <code {...props}>
      {parts.map((part, index) => (
        <Fragment key={index}>
          {index > 0 && <wbr />}
          {inTable || part.length <= SHORT ? <span className="whitespace-nowrap">{part}</span> : part}
        </Fragment>
      ))}
    </code>
  );
}

const BOUNDARIES = [/(?<= )(?=\S)/, /(?<=[.(/])(?=\w{3})/, /(?<=[a-z\d])(?=[A-Z])/];

/**
 * A column of a table is as narrow as its longest part, so names over 16 characters are cut: at spaces, or else after dots,
 * or else before capitals, as in `output` and `Transformation`.
 */
function partsForTable(code: string, [boundary, ...weaker] = BOUNDARIES): string[] {
  if (code.trimEnd().length <= 16 || !boundary) return [code];
  const parts: string[] = [];
  for (const part of code.split(boundary).flatMap((piece) => partsForTable(piece, weaker))) {
    const joined = (parts.at(-1) ?? "") + part;
    if (parts.length > 0 && joined.trimEnd().length <= 16) parts[parts.length - 1] = joined;
    else parts.push(part);
  }
  return parts;
}

/** Everything MDX pages can use without importing it. */
export const mdxComponents: MDXComponents = {
  ...defaultComponents,
  SupportedVersions,
  code: InlineCode,
  pre: ({ children, ...props }) => (
    <CodeBlock {...props}>
      <Pre>{children}</Pre>
    </CodeBlock>
  ),
  table: ScrollTable,
  CliSetup,
  CliStatus,
  ColorTokens,
  Command,
  ComponentGrid,
  ComponentPreview,
  ComponentSource,
  GradleSetup,
  Installation,
  Kui,
  MotionTokens,
  RadiusTokens,
  Screenshot,
  SpacingTokens,
  TypographyTokens,
  Versions,
};
