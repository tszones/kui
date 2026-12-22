import { readFileSync, statSync } from "node:fs";
import { basename, resolve } from "node:path";
import { limits, type RegistryItem, validateItem } from "./registry";
import { convertSvg, iconPropertyName, iconSource } from "./svg";

export const isLocalSvg = (name: string) => /\.svg$/i.test(name);

/** An SVG file of the user as an item that installs one icon. */
export function readLocalSvg(path: string, cwd: string): RegistryItem {
  const refuse = (reason: string): never => {
    throw new Error(`Cannot use ${path}: ${reason}. Nothing was written.`);
  };
  const file = resolve(cwd, path);
  const stats = statSync(file, { throwIfNoEntry: false });
  if (!stats?.isFile()) return refuse("there is no such file");
  if (stats.size > limits.fileBytes) return refuse(`it is larger than ${limits.fileBytes} bytes`);
  const name = basename(path).replace(/\.svg$/i, "");
  const property = iconPropertyName(name);
  if (!property) return refuse("its name has to start with a letter, because the icon is named after it");

  let icon: ReturnType<typeof convertSvg>;
  try {
    icon = convertSvg(readFileSync(file, "utf8"));
  } catch (error) {
    return refuse((error as Error).message);
  }
  const item = {
    name: `icon/${name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 64)}`,
    title: property,
    description: `Made from ${basename(path)}`,
    type: "registry:icon",
    dependencies: [],
    registryDependencies: ["icon"],
    files: [
      {
        path: `icon/${property}.kt`,
        target: `ui/components/icon/${property}.kt`,
        content: iconSource(property, icon),
      },
    ],
    // Without a color of its own, an icon takes the one of the text around it.
    example: icon.colored
      ? [
          "import androidx.compose.ui.graphics.Color",
          `KuiIcon(KuiIcons.${property}, contentDescription = "${property}", color = Color.Unspecified)`,
        ]
      : [`KuiIcon(KuiIcons.${property}, contentDescription = "${property}")`],
  };
  try {
    return validateItem(item, item.name, path);
  } catch (error) {
    return refuse((error as Error).message);
  }
}
