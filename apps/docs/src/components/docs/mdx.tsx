import defaultComponents from "fumadocs-ui/mdx";
import type { MDXComponents } from "mdx/types";
import { type ComponentProps, Fragment } from "react";
import { CliSetup, CliStatus, Kui } from "./cli-setup";
import { CodeBlock, Pre } from "./code-block";
import { Command } from "./command";
import { ComponentGrid } from "./component-grid";
import { ComponentPreview } from "./component-preview";
import { GradleSetup, SupportedVersions, Versions } from "./gradle";
import { Installation } from "./installation";
import { ScrollTable } from "./scroll-table";
import { ComponentSource } from "./source-files";
import { ColorTokens, MotionTokens, RadiusTokens, SpacingTokens, TypographyTokens } from "./tokens";

/** Lets names over 24 characters such as `LocalKuiColors.current.card` wrap after a dot or parenthesis, never inside a word. */
function InlineCode({ children, ...props }: ComponentProps<"code">) {
  return (
    <code {...props}>
      {typeof children === "string" && children.length > 24
        ? children.split(/(?<=[.(])(?=\w)/).map((part, index) => (
            <Fragment key={index}>
              {index > 0 && <wbr />}
              {part}
            </Fragment>
          ))
        : children}
    </code>
  );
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
  SpacingTokens,
  TypographyTokens,
  Versions,
};
