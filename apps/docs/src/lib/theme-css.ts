import tokens from "virtual:kui-tokens";

const kebab = (name: string) => name.replace(/[A-Z]/g, (letter) => `-${letter.toLowerCase()}`);
const block = (mode: "light" | "dark") =>
  tokens.colors.map((token) => `--${kebab(token.name)}:${token[mode]};`).join("");

/** The site is painted with the Kotlin tokens themselves, so previews cannot drift from the theme. */
export const themeCss =
  `:root,.light{${block("light")}}.dark{${block("dark")}}:root,.light{--destructive-fill:var(--destructive);}` +
  `.dark{--destructive-fill:color-mix(in srgb,var(--destructive) ${tokens.darkDestructiveFill * 100}%,transparent);}:root{` +
  tokens.radius.map(({ name, value }) => `--kui-radius-${name}:${value}px;`).join("") +
  tokens.motion.map(({ name, value }) => `--kui-${name.replace("Millis", "")}:${value}ms;`).join("") +
  "}";
