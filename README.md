# MyStore E-Commerce Website

Beginner-friendly frontend e-commerce project built with HTML, CSS and vanilla JavaScript. No frameworks or installation needed.

## Features
- 68 sample products across five categories
- Search and sorting (price and name)
- Add to cart, change quantity, remove items and calculate totals
- Persistent wishlist, cart and demo order history using localStorage
- Checkout form validation and simulated order confirmation
- Responsive layout and optional local shopper profile

## Run
1. Download or clone the source.
2. Open the project folder in VS Code.
3. Start Live Server from index.html, or run `python -m http.server 8000` and open http://localhost:8000.
4. Add a product, go to Cart, and test checkout with sample details.

## Files
- index.html — home and all products
- mobile.html, laptop.html, electronics.html, footwear.html, clothing.html — category pages
- cart.html, checkout.html, thankyou.html — demo shopping flow
- wishlist.html, orders.html, login.html, helpcenter.html — wishlist, demo orders, profile, FAQ
- style.css — common styles
- products.js — product array with names, prices and image paths
- script.js — plain functions for filtering, cart, checkout and localStorage
- tests.js — Node.js built-in tests; run `node --test tests.js`

## Important
This is a frontend learning project. It does not have a database, server, secure authentication, real payment or actual order fulfillment. Cart, profile and demo orders are stored in the browser. No password, address, phone, email or payment credential is stored. Use sample details only.
The original catalog contains remote photos; products that had no local photo display an honest "Photo unavailable" placeholder rather than a potentially unrelated image. Prices are sample values from the original website.

## How it works (for interviews)
The product array is the single source for displaying products and calculating totals. When a product is added, the cart stores its ID and quantity. JavaScript uses a loop to calculate price × quantity and saves the array with localStorage. The same data is loaded by different pages. Checkout validates the form, creates a local demo order, and clears the cart.
