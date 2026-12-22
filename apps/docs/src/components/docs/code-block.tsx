import { type CodeBlockProps, CodeBlock as FumadocsCodeBlock, Pre } from "fumadocs-ui/components/codeblock";
import { useRef } from "react";
import { CopyButton } from "./copy-button";

/** The Fumadocs code block with the copy button of this site, which counts what is copied. */
export function CodeBlock(props: CodeBlockProps) {
  const figure = useRef<HTMLElement>(null);
  return (
    <FumadocsCodeBlock
      {...props}
      ref={figure}
      allowCopy={false}
      // 35 lines: the code under "Usage" fits without a scrollbar of its own.
      viewportProps={{ className: "max-h-217" }}
      Actions={({ className }) => (
        <div className={className}>
          <CopyButton text={() => figure.current!.querySelector("pre")!.textContent} label="Copy code" className="size-6" />
        </div>
      )}
    />
  );
}

export { Pre };
