// Run with: node --test tests.js
const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

function setup(saved = {}, extraIds = []) {
    let storage = new Map(Object.entries(saved));
    function element() {
        return {
            children: [], value: "", textContent: "", hidden: false,
            append(child) { this.children.push(child); },
            addEventListener() {},
            checkValidity() { return true; }
        };
    }
    let elements = new Map();
    for (let id of ["cart-count", "account-link", ...extraIds]) elements.set(id, element());
    let context = vm.createContext({
        localStorage: {
            getItem: key => storage.has(key) ? storage.get(key) : null,
            setItem: (key, value) => storage.set(key, value)
        },
        document: {
            getElementById: id => elements.get(id) || null,
            createElement: element
        },
        window: { location: { href: "" } }
    });
    for (let filename of ["products.js", "script.js"]) {
        vm.runInContext(fs.readFileSync(path.join(__dirname, filename), "utf8"), context);
    }
    return { run: code => vm.runInContext(code, context), storage, elements };
}

test("all catalog products have unique IDs and valid prices", () => {
    let app = setup();
    assert.equal(app.run("products.length"), 68);
    assert.equal(app.run("new Set(products.map(p => p.id)).size"), 68);
    assert.equal(app.run("products.every(p => p.price > 0 && p.name && p.category)"), true);
});
test("search, category and sorting", () => {
    let app = setup();
    assert.equal(app.run("filterProducts('Mobiles', 'nothing', 'default')[0].price"), 24999);
    assert.equal(app.run("filterProducts('Laptops', '', 'low').length"), 6);
    assert.equal(app.run("filterProducts('', 'no such product', 'default').length"), 0);
    assert.equal(app.run("filterProducts('', '', 'low')[0].price"), 499);
    assert.equal(app.run("filterProducts('', '', 'high')[0].price"), 255122);
});
test("add, calculate totals, adjust quantity and remove", () => {
    let app = setup();
    app.run("addToCart(1); addToCart(1); addToCart(6)");
    assert.equal(app.run("cartTotal()"), 264799);
    assert.equal(app.elements.get("cart-count").textContent, 3);
    app.run("changeQuantity(1, -1)");
    assert.equal(app.run("cartTotal()"), 144899);
    app.run("removeFromCart(6)");
    assert.equal(app.run("cartTotal()"), 119900);
    app.run("changeQuantity(1, -1)");
    assert.equal(app.run("cartTotal()"), 0);
});
test("cart and wishlist persist after page reload", () => {
    let app = setup();
    app.run("addToCart(2); toggleWishlist(2)");
    let reload = setup(Object.fromEntries(app.storage));
    assert.equal(reload.run("cartTotal()"), 49999);
    assert.equal(reload.run("wishlist.includes(2)"), true);
    reload.run("toggleWishlist(2)");
    assert.equal(reload.run("wishlist.length"), 0);
});
test("checkout creates an order, preserves totals and clears cart", () => {
    let app = setup();
    assert.equal(app.run("createOrder('Demo COD')"), null);
    app.run("addToCart(1); addToCart(2); createOrder('Demo COD')");
    assert.equal(app.run("orders[0].total"), 169899);
    assert.equal(app.run("orders[0].items.length"), 2);
    assert.equal(app.run("cart.length"), 0);
    let reload = setup(Object.fromEntries(app.storage));
    assert.equal(reload.run("orders[0].total"), 169899);
});
test("catalog page renders cards and search result", () => {
    let app = setup({}, ["product-list", "search", "sort", "result-count"]);
    assert.equal(app.elements.get("product-list").children.length, 68);
    app.elements.get("search").value = "Nothing Phone";
    app.run("showProducts()");
    assert.equal(app.elements.get("result-count").textContent, "1 products");
});
test("checkout page blocks empty cart", () => {
    let app = setup({}, ["checkout-items","checkout-total","place-order","checkout-form","payment","checkout-message"]);
    assert.equal(app.elements.get("place-order").disabled, true);
    app.run("addToCart(1); showCheckout()");
    assert.equal(app.elements.get("place-order").disabled, false);
    assert.equal(app.elements.get("checkout-total").textContent, "₹1,19,900");
});
test("all pages include script and stylesheet files", () => {
    let files = fs.readdirSync(__dirname).filter(f => f.endsWith(".html"));
    assert.equal(files.length, 13);
    for (let file of files) {
        let source = fs.readFileSync(path.join(__dirname,file),"utf8");
        for (let match of source.matchAll(/(?:href|src)="([^"#]+)"/g)) {
            assert.ok(fs.existsSync(path.join(__dirname, match[1])), file + ": " + match[1]);
        }
    }
});
