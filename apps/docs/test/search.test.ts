import { expect, test } from "bun:test";
import { createSearchAPI } from "fumadocs-core/search/server";
import { pageIndex, titlesFirst } from "../src/lib/search";

const page = (title: string, text: string) =>
  pageIndex({ url: `/docs/${title}`, title, structuredData: { headings: [], contents: [{ heading: undefined, content: text }] } });

const api = createSearchAPI("advanced", {
  indexes: [
    page("Accessibility", "Give a KuiIconButton a label. An iconbutton without one is silent."),
    page("Alert Dialog", "Asks before something is deleted."),
    page("Dialog", "A box over the page."),
    page("Icon", "Draws an icon, for example in a button."),
    page("Icon Button", "A square button for one icon."),
    page("Tab Bar", "The main pages of an app."),
  ],
});
const find = async (query: string) => titlesFirst({ query, items: await api.search(query) }).items;

test("a name is found with and without the space", async () => {
  for (const [title, ...queries] of [
    ["Icon Button", "icon button", "iconbutton", "IconButton", "icon-button", "iconb"],
    ["Alert Dialog", "alert dialog", "alertdialog", "alertd"],
    ["Tab Bar", "tab bar", "tabbar"],
  ]) {
    for (const query of queries) expect([query, (await find(query))[0]?.content]).toEqual([query, title]);
  }
});

test("the name in one word is not among the results", async () => {
  expect((await find("iconbutton")).map(({ content }) => content)).not.toContain("IconButton");
});
