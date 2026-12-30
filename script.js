// Data comes from the Spring Boot backend, not localStorage.
let products = [];
let cart = { items: [], total: 0 };
let wishlist = [];
let orders = [];
let account = { authenticated: false };

// 1. HTTP requests and small helper functions.
async function api(path, method = "GET", body = null, form = false) {
    let options = { method: method, headers: {} };
    if (method !== "GET") {
        let response = await fetch("/api/csrf");
        if (!response.ok) throw new Error("Cannot connect to server.");
        let csrf = await response.json();
        options.headers[csrf.headerName] = csrf.token;
    }
    if (body !== null) {
        if (form) {
            options.headers["Content-Type"] = "application/x-www-form-urlencoded";
            options.body = new URLSearchParams(body).toString();
        } else {
            options.headers["Content-Type"] = "application/json";
            options.body = JSON.stringify(body);
        }
    }
    let response = await fetch("/api" + path, options);
    if (!response.ok) {
        if (response.status === 401) throw new Error("Sign in first, or check your email and password.");
        if (response.status === 409) throw new Error("This email is already registered.");
        if (response.status === 422) throw new Error("Product unavailable or insufficient stock. Please adjust your cart.");
        if (response.status === 404) throw new Error("Product not found.");
        if (response.status === 400) throw new Error("Please check the information entered.");
        if (response.status === 403) throw new Error("Request blocked. Refresh the page and try again.");
        throw new Error("Request failed. Please try again.");
    }
    if (response.status === 204) return null;
    return response.json();
}

function getElement(id) { return document.getElementById(id); }
function makeElement(tag, text, className) {
    let element = document.createElement(tag);
    element.textContent = text || "";
    if (className) element.className = className;
    return element;
}
function makeButton(text, action, className) {
    let button = makeElement("button", text, className);
    button.type = "button";
    button.addEventListener("click", async function () {
        button.disabled = true;
        try { await action(); }
        catch (error) { showStatus(error.message); }
        finally { button.disabled = false; }
    });
    return button;
}
function rupees(price) { return "₹" + price.toLocaleString("en-IN"); }
function showStatus(message) {
    let status = getElement("app-status");
    if (status) {
        status.textContent = message;
        status.hidden = !message;
    }
}
function requireLogin() {
    if (!account.authenticated) {
        showStatus("Please sign in or create an account first.");
        return false;
    }
    return true;
}
function findProduct(id) {
    for (let product of products) if (product.id === id) return product;
    return null;
}
function updateCount() {
    let count = 0;
    for (let item of cart.items) count += item.quantity;
    getElement("cart-count").textContent = count;
}

// 2. Product cards, search, and sorting.
function makePhoto(product) {
    if (!product.image) return makeElement("div", "Photo unavailable", "photo-placeholder");
    let image = document.createElement("img");
    image.src = product.image;
    image.alt = product.name;
    image.loading = "lazy";
    return image;
}
function productCard(product) {
    let card = makeElement("article", "", "product-card");
    card.append(makePhoto(product));
    card.append(makeElement("h3", product.name));
    card.append(makeElement("small", product.category, "muted"));
    card.append(makeElement("div", rupees(product.price), "price"));
    card.append(makeElement("span", product.stock > 0 ? product.stock + " in stock" : "Out of stock", "muted"));
    let actions = makeElement("div", "", "actions");
    let addButton = makeButton("Add to cart", async function () {
        if (!requireLogin()) return;
        cart = await api("/cart/" + product.id, "POST");
        updateCount();
        showStatus(product.name + " added to cart.");
    });
    addButton.disabled = product.stock <= 0;
    actions.append(addButton);
    let label = wishlist.includes(product.id) ? "Remove saved" : "Wishlist";
    actions.append(makeButton(label, async function () {
        if (!requireLogin()) return;
        wishlist = await api("/wishlist/" + product.id, "POST");
        showProducts();
        showWishlist();
        showStatus("Wishlist updated.");
    }, "secondary"));
    card.append(actions);
    return card;
}
function filterProducts(category, search, sort) {
    let matches = [];
    for (let product of products) {
        let categoryMatches = category === "" || product.category === category;
        let searchMatches = (product.name + " " + product.category).toLowerCase().includes(search.toLowerCase().trim());
        if (categoryMatches && searchMatches) matches.push(product);
    }
    if (sort === "low") matches.sort(function (a, b) { return a.price - b.price; });
    if (sort === "high") matches.sort(function (a, b) { return b.price - a.price; });
    if (sort === "name") matches.sort(function (a, b) { return a.name.localeCompare(b.name); });
    return matches;
}
function showProducts() {
    let list = getElement("product-list");
    if (!list) return;
    let category = getElement("category") ? getElement("category").value : "";
    let matches = filterProducts(category, getElement("search").value, getElement("sort").value);
    list.textContent = "";
    getElement("result-count").textContent = matches.length + (matches.length === 1 ? " product" : " products");
    for (let product of matches) list.append(productCard(product));
    if (matches.length === 0) list.append(makeElement("p", "No products match your search."));
}
function showWishlist() {
    let list = getElement("wishlist-list");
    if (!list) return;
    list.textContent = "";
    for (let id of wishlist) {
        let product = findProduct(id);
        if (product) list.append(productCard(product));
    }
    if (!account.authenticated) list.append(makeElement("p", "Sign in to see your wishlist."));
    else if (wishlist.length === 0) list.append(makeElement("p", "Your wishlist is empty."));
}

// 3. Cart: update quantities in the database.
async function changeQuantity(id, quantity) {
    cart = await api("/cart/" + id, "PUT", { quantity: quantity });
    updateCount();
    showCart();
}
function showCart() {
    let list = getElement("cart-items");
    if (!list) return;
    list.textContent = "";
    for (let item of cart.items) {
        let row = makeElement("article", "", "cart-row");
        row.append(makeElement("strong", item.name));
        row.append(makeElement("span", rupees(item.price) + " each"));
        row.append(makeElement("small", !item.active ? "Unavailable" : "Stock: " + item.stock, "muted"));
        row.append(makeButton("−", function () { return changeQuantity(item.id, item.quantity - 1); }, "secondary"));
        row.append(makeElement("span", String(item.quantity)));
        row.append(makeButton("+", function () { return changeQuantity(item.id, item.quantity + 1); }, "secondary"));
        row.append(makeElement("strong", rupees(item.price * item.quantity)));
        row.append(makeButton("Remove", function () { return changeQuantity(item.id, 0); }, "secondary"));
        list.append(row);
    }
    if (!account.authenticated) list.append(makeElement("p", "Sign in to see your cart."));
    else if (cart.items.length === 0) list.append(makeElement("p", "Your cart is empty. Visit Home to shop."));
    getElement("cart-total").textContent = rupees(cart.total);
    getElement("checkout-link").hidden = cart.items.length === 0;
}

// 4. Checkout and order history.
function showCheckout() {
    let list = getElement("checkout-items");
    if (!list) return;
    list.textContent = "";
    for (let item of cart.items) {
        list.append(makeElement("p", item.name + " × " + item.quantity + " — " + rupees(item.price * item.quantity)));
    }
    if (!account.authenticated) list.append(makeElement("p", "Sign in before checkout."));
    else if (!cart.items.length) list.append(makeElement("p", "Your cart is empty."));
    getElement("checkout-total").textContent = rupees(cart.total);
    getElement("place-order").disabled = !account.authenticated || !cart.items.length || cart.items.some(item => !item.active || item.quantity > item.stock);
    if (cart.items.some(item => !item.active || item.quantity > item.stock)) showStatus("Update unavailable items in your cart before checkout.");
    if (account.authenticated) {
        getElement("customer").value = account.name;
        getElement("customer-email").value = account.email;
    }
}
async function placeOrder(event) {
    event.preventDefault();
    let button = getElement("place-order");
    button.disabled = true;
    try {
        if (!requireLogin()) return;
        await api("/orders", "POST", {
            name: getElement("customer").value,
            email: getElement("customer-email").value,
            phone: getElement("customer-phone").value,
            address: getElement("customer-address").value,
            pin: getElement("customer-pin").value,
            payment: getElement("payment").value
        });
        window.location.href = "thankyou.html";
    } catch (error) {
        showStatus(error.message);
    } finally {
        button.disabled = false;
    }
}
function showOrders() {
    let list = getElement("orders-list");
    if (list) {
        list.textContent = "";
        if (!account.authenticated) list.append(makeElement("p", "Sign in to see your orders."));
        else if (!orders.length) list.append(makeElement("p", "No demo orders yet."));
        for (let order of orders) {
            let box = makeElement("article", "", "order");
            box.append(makeElement("h3", "Order #" + order.id));
            box.append(makeElement("p", new Date(order.date).toLocaleString("en-IN")));
            for (let item of order.items) {
                box.append(makeElement("p", item.name + " × " + item.quantity + " — " + rupees(item.price * item.quantity)));
            }
            box.append(makeElement("strong", rupees(order.total) + " · " + order.payment));
            list.append(box);
        }
    }
    let confirmation = getElement("order-confirmation");
    if (confirmation && orders.length > 0) {
        confirmation.textContent = "Demo order #" + orders[0].id + " saved. Total: " + rupees(orders[0].total);
    }
}

// 5. Register, sign in, and sign out using Spring Security.
function showAccount() {
    getElement("account-link").textContent = account.authenticated ? "Hi, " + account.name : "Sign in";
    if (account.admin) {
        let link = makeElement("a", "Admin");
        link.href = "admin.html";
        document.querySelector("nav").append(link);
    }
    if (getElement("signed-in")) {
        getElement("signed-in").hidden = !account.authenticated;
        getElement("account-forms").hidden = account.authenticated;
        getElement("profile-message").textContent = account.authenticated ? account.name + " · " + account.email : "";
    }
}
async function register(event) {
    event.preventDefault();
    let button = getElement("register-form").querySelector("button");
    button.disabled = true;
    try {
        await api("/register", "POST", {
            name: getElement("register-name").value,
            email: getElement("register-email").value,
            password: getElement("register-password").value
        });
        getElement("login-email").value = getElement("register-email").value;
        getElement("register-password").value = "";
        getElement("register-form").reset();
        showStatus("Account created. Sign in with your email and password.");
    } catch (error) { showStatus(error.message); }
    finally { button.disabled = false; }
}
async function login(event) {
    event.preventDefault();
    let button = getElement("login-form").querySelector("button");
    button.disabled = true;
    try {
        await api("/login", "POST", {
            email: getElement("login-email").value,
            password: getElement("login-password").value
        }, true);
        window.location.href = "index.html";
    } catch (error) { showStatus(error.message); }
    finally { button.disabled = false; }
}
async function logout() {
    try {
        await api("/logout", "POST");
        window.location.href = "index.html";
    } catch (error) { showStatus(error.message); }
}

// 6. Load server data when the page opens.
async function start() {
    try {
        products = await api("/products");
        account = await api("/me");
        if (account.authenticated) {
            cart = await api("/cart");
            wishlist = await api("/wishlist");
            if (getElement("orders-list") || getElement("order-confirmation")) orders = await api("/orders");
        }
        updateCount();
        showAccount();
        showProducts();
        showWishlist();
        showCart();
        showCheckout();
        showOrders();
        if (getElement("search")) getElement("search").addEventListener("input", showProducts);
        if (getElement("sort")) getElement("sort").addEventListener("change", showProducts);
        if (getElement("checkout-form")) getElement("checkout-form").addEventListener("submit", placeOrder);
        if (getElement("register-form")) getElement("register-form").addEventListener("submit", register);
        if (getElement("login-form")) getElement("login-form").addEventListener("submit", login);
        if (getElement("logout")) getElement("logout").addEventListener("click", logout);
        if (getElement("admin-panel")) await startAdmin();
    } catch (error) {
        showStatus("Could not load MyStore. Start the Spring Boot server and open http://localhost:8080.");
    }
}
// 7. Admin inventory. The server checks the administrator role on every request.
let inventory = [];

async function startAdmin() {
    if (!account.admin) { showStatus("Administrator access required."); return; }
    getElement("admin-panel").hidden = false;
    getElement("admin-form").addEventListener("submit", saveProduct);
    getElement("admin-clear").addEventListener("click", clearProduct);
    getElement("admin-search").addEventListener("input", renderInventory);
    await loadInventory();
}

async function loadInventory() {
    inventory = await api("/admin/products");
    renderInventory();
}

function renderInventory() {
    let list = getElement("admin-products");
    let query = getElement("admin-search").value.toLowerCase().trim();
    list.textContent = "";
    for (let p of inventory) {
        if (!(p.name + " " + p.category).toLowerCase().includes(query)) continue;
        let row = makeElement("article", "", "order");
        row.append(makeElement("strong", p.name));
        row.append(makeElement("p", p.category + " · " + rupees(p.price) + " · " + p.stock + " in stock" + (p.active ? "" : " · Archived")));
        let actions = makeElement("div", "", "actions");
        actions.append(makeButton("Edit", () => editProduct(p), "secondary"));
        if (p.active) actions.append(makeButton("Archive", async () => {
            if (!window.confirm("Hide this product from customers?")) return;
            await api("/admin/products/" + p.id, "DELETE");
            await loadInventory();
            showStatus("Product archived. Edit it to restore visibility.");
        }, "secondary"));
        row.append(actions);
        list.append(row);
    }
    if (!list.children.length) list.append(makeElement("p", "No matching products."));
}

function editProduct(p) {
    getElement("product-id").value = p.id;
    getElement("product-name").value = p.name;
    getElement("product-price").value = p.price;
    getElement("product-category").value = p.category;
    getElement("product-image").value = p.image || "";
    getElement("product-stock").value = p.stock;
    getElement("product-active").value = String(p.active);
    getElement("product-name").focus();
}

function clearProduct() {
    getElement("admin-form").reset();
    getElement("product-id").value = "";
}

async function saveProduct(event) {
    event.preventDefault();
    let id = getElement("product-id").value;
    let button = getElement("admin-form").querySelector("button");
    button.disabled = true;
    try {
        await api("/admin/products" + (id ? "/" + id : ""), id ? "PUT" : "POST", {
            name: getElement("product-name").value,
            price: Number(getElement("product-price").value),
            category: getElement("product-category").value,
            image: getElement("product-image").value,
            stock: Number(getElement("product-stock").value),
            active: getElement("product-active").value === "true"
        });
        clearProduct();
        await loadInventory();
        showStatus("Product saved.");
    } catch (error) { showStatus(error.message); }
    finally { button.disabled = false; }
}

start();
