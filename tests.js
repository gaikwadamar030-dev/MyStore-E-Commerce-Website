// Run with node --test tests.js
const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

test("catalog seed has 68 products and IDs are unique", () => {
    const products = JSON.parse(fs.readFileSync("src/main/resources/products.json", "utf8"));
    assert.equal(products.length, 68);
    assert.equal(new Set(products.map(p => p.id)).size, 68);
    for (const p of products) {
        assert.ok(p.price > 0 && p.name);
        if (p.image) assert.ok(fs.existsSync(p.image));
    }
});

test("all 14 HTML pages link to existing files", () => {
    const files = fs.readdirSync(".").filter(f => f.endsWith(".html"));
    assert.equal(files.length, 14);
    for (const file of files) {
        const source = fs.readFileSync(file, "utf8");
        for (const match of source.matchAll(/(?:href|src)="([^"#]+)"/g)) {
            assert.ok(fs.existsSync(path.join(".", match[1])), file + ": " + match[1]);
        }
    }
});

test("product filter works with server data", () => {
    const source = fs.readFileSync("script.js", "utf8").replace(/start\(\);\s*$/, "");
    const context = vm.createContext({});
    vm.runInContext(source, context);
    const products = JSON.parse(fs.readFileSync("src/main/resources/products.json", "utf8"));
    context.testProducts = products;
    vm.runInContext("products = testProducts", context);
    assert.equal(vm.runInContext("filterProducts('Mobiles', 'Nothing', 'default')[0].price", context), 24999);
    assert.equal(vm.runInContext("filterProducts('', '', 'low')[0].price", context), 499);
    assert.equal(vm.runInContext("filterProducts('', 'notfound', 'default').length", context), 0);
});

test("API helper sends CSRF token and JSON body", async () => {
    const source = fs.readFileSync("script.js", "utf8").replace(/start\(\);\s*$/, "");
    const requests = [];
    const context = vm.createContext({
        fetch: async (url, options) => {
            requests.push({ url, options });
            if (url === "/api/csrf") return { ok: true, json: async () => ({ headerName: "X-CSRF-TOKEN", token: "demo-token" }) };
            return { ok: true, status: 200, json: async () => ({ total: 100 }) };
        }
    });
    vm.runInContext(source, context);
    await vm.runInContext("api('/cart/1', 'PUT', { quantity: 2 })", context);
    assert.equal(requests[1].options.headers["X-CSRF-TOKEN"], "demo-token");
    assert.equal(requests[1].options.body, '{"quantity":2}');
});
