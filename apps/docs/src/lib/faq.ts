/** A question and the answer a page shows under it, as `FAQPage` lists them. */
export type FaqEntry = { question: string; answer: string };

/** The inline Markdown that prose uses: links, images, and code. Everything else stays as written. */
function plainText(text: string): string {
  return text
    .replace(/!\[([^\]]*)\]\([^)]*\)/g, "$1")
    .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
    .replace(/`([^`]+)`/g, "$1")
    .replace(/\*\*([^*]+)\*\*/g, "$1")
    .replace(/\s+/g, " ")
    .trim();
}

/**
 * The questions and answers of a page, read from its Markdown: each third-level heading is a question, and the
 * paragraphs below it are its answer, without the Markdown that links and code are written with.
 */
export function faqEntries(markdown: string): FaqEntry[] {
  const entries: FaqEntry[] = [];
  let question: string | undefined;
  let paragraphs: string[] = [];
  let lines: string[] = [];

  const endParagraph = () => {
    const text = plainText(lines.join(" "));
    if (text) paragraphs.push(text);
    lines = [];
  };
  const endQuestion = () => {
    endParagraph();
    if (question !== undefined && paragraphs.length > 0) entries.push({ question, answer: paragraphs.join("\n\n") });
    question = undefined;
    paragraphs = [];
  };

  for (const line of markdown.split("\n")) {
    const heading = line.match(/^(#{1,6})\s+(.*)$/);
    if (heading) {
      endQuestion();
      if (heading[1] === "###") question = plainText(heading[2] ?? "");
      continue;
    }
    if (line.trim() === "") {
      endParagraph();
      continue;
    }
    if (question !== undefined) lines.push(line.trim());
  }
  endQuestion();
  return entries;
}
