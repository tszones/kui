import { createInterface } from "node:readline";

/** Whether a question would reach a person. Pipes, CI, and agents get an error instead. */
export function isInteractive(): boolean {
  return Boolean(process.stdin.isTTY && process.stdout.isTTY && !process.env.CI);
}

function ask(question: string): Promise<string> {
  const terminal = createInterface({ input: process.stdin, output: process.stdout });
  return new Promise((resolve, reject) => {
    // Ctrl+C and Ctrl+D close the interface without an answer.
    terminal.on("close", () => reject(new Error("\nCancelled. Nothing was written.")));
    terminal.question(question, (answer) => {
      resolve(answer.trim());
      terminal.close();
    });
  });
}

/** Asks until the answer is one of the listed numbers. */
export async function choose(title: string, choices: string[]): Promise<number> {
  console.log(title);
  for (const [index, choice] of choices.entries()) console.log(`  ${index + 1}  ${choice}`);
  for (;;) {
    const answer = await ask(`Number (1-${choices.length}): `);
    const index = /^\d+$/.test(answer) ? Number(answer) - 1 : -1;
    if (index >= 0 && index < choices.length) return index;
  }
}

/** Asks until `problem` returns null for the answer. */
export async function askText(question: string, problem: (answer: string) => string | null): Promise<string> {
  for (;;) {
    const answer = await ask(question);
    const reason = problem(answer);
    if (reason === null) return answer;
    console.log(reason);
  }
}

/** Only an explicit yes counts. */
export async function confirm(question: string): Promise<boolean> {
  return /^y(es)?$/i.test(await ask(`${question} (y/N) `));
}
