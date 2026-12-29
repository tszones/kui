import { expect, test } from "bun:test";
import { createSearchAPI } from "fumadocs-core/search/server";
import { pageIndex, titlesFirst } from "../src/lib/search";

const page = (title: string, text: string, url = `/docs/${title}`) =>
  pageIndex({ url, title, structuredData: { headings: [], contents: [{ heading: undefined, content: text }] } });

const guide = "/docs/shadcn-for-compose";
const components = [
  { name: "button", title: "Button" },
  { name: "button-group", title: "Button Group" },
  { name: "avatar", title: "Avatar" },
  { name: "carousel", title: "Carousel" },
];
const api = createSearchAPI("advanced", {
  indexes: [
    page("Accessibility", "Give a KuiIconButton a label. An iconbutton without one is silent."),
    page("Alert Dialog", "Asks before something is deleted."),
    page("Dialog", "A box over the page."),
    page("Icon", "Draws an icon, for example in a button."),
    page("Icon Button", "A square button for one icon."),
    page("Tab Bar", "The main pages of an app."),
    page("Aspect Ratio", "Reserve space with Modifier.aspectRatio.", "/docs/components/aspect-ratio"),
    page("Theming", "Colors from shadcn/ui."),
    ...components.map(({ name, title }) => page(title, `How to use ${title}.`, `/docs/components/${name}`)),
    pageIndex({ url: guide, title: "shadcn/ui for Kotlin and Jetpack Compose", structuredData: { headings: [], contents: [] } }),
  ],
});
const find = async (query: string) => titlesFirst({ query, items: await api.search(query) }, components).items;

test("a name is found with and without the space", async () => {
  for (const [title, ...queries] of [
    ["Icon Button", "icon button", "iconbutton", "IconButton", "icon-button", "iconb"],
    ["Alert Dialog", "alert dialog", "alertdialog", "alertd"],
    ["Tab Bar", "tab bar", "tabbar"],
    ["Aspect Ratio", "aspect ratio", "aspect-ratio", "AspectRatio"],
    ["Carousel", "carousel"],
  ]) {
    for (const query of queries) expect([query, (await find(query))[0]?.content]).toEqual([query, title]);
  }
});

test("the Kotlin guide comes first with or without the slash in shadcn/ui", async () => {
  for (const query of ["shadcnui", "ShadcnUI", "shadcn/ui", "shadcn ui", "kotlin shadcnui", "shadcn kotlin"]) {
    expect([query, (await find(query))[0]?.url]).toEqual([query, guide]);
  }
  expect((await find("shadcnui")).map(({ content }) => content)).toEqual(["shadcn/ui for Kotlin and Jetpack Compose"]);
  expect(await find("myshadcnui")).toEqual([]);
});

test("a shadcn alias and an exact component name show both pages first, in either order", async () => {
  for (const { name, title } of components) {
    for (const alias of ["shadcnui", "Shadcn/UI", "shadcn ui", "shadcn"]) {
      for (const query of [`${alias} ${title}`, `${name} ${alias}`]) {
        const ids = (await find(query)).map((item) => item.id);
        const url = `/docs/components/${name}`;
        expect([query, ...ids.slice(0, 2)]).toEqual([query, url, guide]);
        expect(ids.filter((id) => id === url || id === guide)).toHaveLength(2);
      }
    }
  }
});

test("both links survive when the search limit excludes either page", async () => {
  for (const term of ["shadcn/ui", "ButtonGroup"]) {
    const result = titlesFirst({ query: "shadcn/ui ButtonGroup", items: await api.search(term) }, components);
    expect(result.items.slice(0, 2).map((item) => item.id)).toEqual(["/docs/components/button-group", guide]);
  }
});

test("partial names, other pages and extra terms keep their usual ranking", async () => {
  for (const query of ["shadcnui butt", "shadcnui theming", "myshadcnui button", "shadcnui button extra", "button shadcnuiX"]) {
    const data = { query, items: await api.search(query) };
    expect(titlesFirst(data, components)).toEqual(titlesFirst(data, []));
  }
});

test("the name in one word is not among the results", async () => {
  expect((await find("iconbutton")).map(({ content }) => content)).not.toContain("IconButton");
});
