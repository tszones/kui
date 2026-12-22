import { createHash } from "node:crypto";

export const sha256 = (content: string | Buffer) => createHash("sha256").update(content).digest("hex");

/** A source file of the project as the text that gets compared and merged, and what it takes to write it back alike. */
export type SourceText = { text: string; crlf: boolean; bom: boolean };

/** Null when the file is not UTF-8. Merging it as text would destroy it. */
export function readSource(bytes: Buffer): SourceText | null {
  let text: string;
  try {
    text = new TextDecoder("utf-8", { fatal: true, ignoreBOM: true }).decode(bytes);
  } catch {
    return null;
  }
  const bom = text.startsWith("\ufeff");
  const windows = text.split("\r\n").length - 1;
  return {
    text: (bom ? text.slice(1) : text).replaceAll("\r\n", "\n"),
    // A mixed file gets the line ending that most lines have.
    crlf: windows > 0 && windows * 2 >= text.split("\n").length - 1,
    bom,
  };
}

export function writeSource(text: string, like: SourceText | null): Buffer {
  const lines = like?.crlf ? text.replaceAll("\n", "\r\n") : text;
  return Buffer.from(like?.bom ? `\ufeff${lines}` : lines, "utf8");
}
