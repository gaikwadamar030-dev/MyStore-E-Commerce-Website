// 1. Save and read data in the browser.
function readData(key, defaultValue) {
    try {
        let value = localStorage.getItem(key);
        if (value === null) return defaultValue;
        return JSON.parse(value);
    } catch (error) {
        return defaultValue;
    }
}
function saveData(key, value) {
    localStorage.setItem(key, JSON.stringify(value));
}

let cart = readData("mystore-cart", []);
let wishlist = readData("mystore-wishlist", []);
let orders = readData("mystore-orders", []);
let profile = readData("mystore-profile", "");

// 2. Small reusable functions.
function getElement(id) {
    return document.getElementById(id);
}
function makeElement(tag, text, className) {
    let element = document.createElement(tag);
    element.textContent = text || "";
    if (className) element.className = className;
    return element;
}
function makeButton(text, action, className) {
    let button = makeElement("button", text, className);
    button.type = "button";
    button.addEventListener("click", action);
    return button;
}
function rupees(price) {
    return "₹" + price.toLocaleString("en-IN");
}
function findProduct(id) {
    for (let product of products) {
        if (product.id === id) return product;
    }
    return null;
}
function updateCount() {
    let count = 0;
    for (let item of cart) count += item.quantity;
    getElement("cart-count").textContent = count;
}
function showNotice(message) {
    let notice = getElement("notice");
    if (notice) notice.textContent = message;
}
function cartTotal() {
    let total = 0;
    for (let item of cart) {
        let product = findProduct(item.id);
        if (product) total += product.price * item.quantity;
    }
    return total;
}

// 3. Cart and wishlist operations.
function addToCart(id) {
    if (!findProduct(id)) return;
    for (let item of cart) {
        if (item.id === id) {
            item.quantity++;
            saveCart();
            return;
        }
    }
    cart.push({ id: id, quantity: 1 });
    saveCart();
}
function saveCart() {
    saveData("mystore-cart", cart);
    updateCount();
}
function changeQuantity(id, change) {
    for (let i = 0; i < cart.length; i++) {
        if (cart[i].id === id) {
            cart[i].quantity += change;
            if (cart[i].quantity <= 0) cart.splice(i, 1);
            break;
        }
    }
    saveCart();
    showCart();
}
function removeFromCart(id) {
    for (let i = 0; i < cart.length; i++) {
        if (cart[i].id === id) {
            cart.splice(i, 1);
            break;
        }
    }
    saveCart();
    showCart();
}
function toggleWishlist(id) {
    let index = wishlist.indexOf(id);
    if (index === -1) wishlist.push(id);
    else wishlist.splice(index, 1);
    saveData("mystore-wishlist", wishlist);
    showProducts();
    showWishlist();
}

// 4. Product cards, search and sorting.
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
    let actions = makeElement("div", "", "actions");
    actions.append(makeButton("Add to cart", function () {
        addToCart(product.id);
        showNotice(product.name + " added to cart.");
    }));
    let label = "Wishlist";
    if (wishlist.includes(product.id)) label = "Remove saved";
    actions.append(makeButton(label, function () {
        toggleWishlist(product.id);
        showNotice("Wishlist updated.");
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
    let category = "";
    if (getElement("category")) category = getElement("category").value;
    let matches = filterProducts(category, getElement("search").value, getElement("sort").value);
    list.textContent = "";
    getElement("result-count").textContent = matches.length + " products";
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
    if (wishlist.length === 0) list.append(makeElement("p", "Your wishlist is empty."));
}

// 5. Display cart with quantity controls.
function showCart() {
    let list = getElement("cart-items");
    if (!list) return;
    list.textContent = "";
    for (let item of cart) {
        let product = findProduct(item.id);
        if (!product) continue;
        let row = makeElement("article", "", "cart-row");
        row.append(makeElement("strong", product.name));
        row.append(makeElement("span", rupees(product.price) + " each"));
        row.append(makeButton("−", function () { changeQuantity(item.id, -1); }, "secondary"));
        row.append(makeElement("span", String(item.quantity)));
        row.append(makeButton("+", function () { changeQuantity(item.id, 1); }, "secondary"));
        row.append(makeElement("strong", rupees(product.price * item.quantity)));
        row.append(makeButton("Remove", function () { removeFromCart(item.id); }, "secondary"));
        list.append(row);
    }
    if (cart.length === 0) list.append(makeElement("p", "Your cart is empty. Visit Home to shop."));
    getElement("cart-total").textContent = rupees(cartTotal());
    getElement("checkout-link").hidden = cart.length === 0;
}

// 6. Demo checkout and order history. No personal details or payment data are saved.
function showCheckout() {
    let list = getElement("checkout-items");
    if (!list) return;
    list.textContent = "";
    for (let item of cart) {
        let product = findProduct(item.id);
        if (product) list.append(makeElement("p", product.name + " × " + item.quantity + " — " + rupees(product.price * item.quantity)));
    }
    if (cart.length === 0) list.append(makeElement("p", "Your cart is empty."));
    getElement("checkout-total").textContent = rupees(cartTotal());
    getElement("place-order").disabled = cart.length === 0;
}
function createOrder(payment) {
    if (cart.length === 0) return null;
    let order = {
        id: "MS-" + Date.now(),
        date: new Date().toISOString(),
        items: [],
        total: cartTotal(),
        payment: payment
    };
    for (let item of cart) {
        let product = findProduct(item.id);
        if (product) order.items.push({ name: product.name, quantity: item.quantity, price: product.price });
    }
    orders.unshift(order);
    saveData("mystore-orders", orders);
    cart = [];
    saveCart();
    return order;
}
function placeOrder(event) {
    event.preventDefault();
    if (!getElement("checkout-form").checkValidity()) return;
    let order = createOrder(getElement("payment").value);
    if (order) window.location.href = "thankyou.html";
    else getElement("checkout-message").textContent = "Add an item to your cart first.";
}
function showOrders() {
    let list = getElement("orders-list");
    if (!list) return;
    if (orders.length === 0) list.append(makeElement("p", "No demo orders yet."));
    for (let order of orders) {
        let box = makeElement("article", "", "order");
        box.append(makeElement("h3", order.id));
        box.append(makeElement("p", new Date(order.date).toLocaleString("en-IN")));
        for (let item of order.items) {
            box.append(makeElement("p", item.name + " × " + item.quantity + " — " + rupees(item.price * item.quantity)));
        }
        box.append(makeElement("strong", rupees(order.total) + " · " + order.payment));
        list.append(box);
    }
}

// 7. Local demo profile (not real login).
function showProfile() {
    getElement("account-link").textContent = profile ? "Hi, " + profile : "Profile";
    if (getElement("profile-name")) {
        getElement("profile-name").value = profile;
        getElement("profile-message").textContent = profile ? "Saved locally as " + profile + "." : "";
        getElement("logout").hidden = !profile;
    }
}
function saveProfile(event) {
    event.preventDefault();
    let name = getElement("profile-name").value.trim();
    if (!name) return;
    profile = name;
    saveData("mystore-profile", profile);
    showProfile();
}
function clearProfile() {
    profile = "";
    saveData("mystore-profile", profile);
    showProfile();
}

// 8. Run only the functions needed by the current HTML page.
updateCount();
showProducts();
showWishlist();
showCart();
showCheckout();
showOrders();
showProfile();
if (getElement("search")) getElement("search").addEventListener("input", showProducts);
if (getElement("sort")) getElement("sort").addEventListener("change", showProducts);
if (getElement("checkout-form")) getElement("checkout-form").addEventListener("submit", placeOrder);
if (getElement("profile-form")) getElement("profile-form").addEventListener("submit", saveProfile);
if (getElement("logout")) getElement("logout").addEventListener("click", clearProfile);
if (getElement("order-confirmation") && orders.length > 0) {
    getElement("order-confirmation").textContent = "Demo order " + orders[0].id + " placed successfully. Total: " + rupees(orders[0].total);
}
