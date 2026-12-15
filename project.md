# Padel Equipment Rental & Management System
**Platform:** Android (Kotlin + XML) · **DB:** Firebase (Auth, Firestore, Storage) · **Arch:** MVVM

## Requirements
**Player:** Sign-up & Login · Birthdate via calendar · Remember me & forget password · Navigate categories/products (Rackets, Balls, Shoes, Bags, Accessories) · Search by text, voice, barcode (camera) · Add multiple items to rental cart · Edit cart quantity · Calculate total cost before submission

**Owner:** Add/Edit/Delete equipment · Create categories · Set rental price & available quantity · Transaction report of rentals/returns on a specific date

**Other:** Firebase DB · GitHub with history & team collaboration · GUI components · Lab assessments

## DB Schema (Firestore)
| Collection | Fields |
|---|---|
| `users` | uid, name, email, phone, birthdate, role (player/owner) |
| `categories` | id, name, imageUrl |
| `equipment` | id, name, nameLower, categoryId, pricePerDay, availableQuantity, barcode, imageUrl |
| `rentals` | id, userId, items[{equipmentId, name, qty, pricePerDay}], days, totalCost, status (rented/returned), rentDate, returnDate |

**Total cost** = Σ(pricePerDay × qty) × days · Submit decreases stock, return increases it.

## Screens (16)
**Auth (4):** Splash · Login · Sign Up · Forgot Password
**Player (7):** Home (categories) · Category Products · Product Details · Search · Barcode Scanner · Cart · My Rentals
**Owner (5):** Dashboard · Categories · Equipment List · Add/Edit Equipment · Date Report (+ mark returned)

## Task Split
| Member | Part |
|---|---|
| **M1** | Firebase init, schema, models, security rules, sample data |
| **M2** | Project setup + GitHub repo, Splash, Login, Sign Up (birthdate calendar), Remember me, Forgot Password |
| **M3** | Player: Home, Categories, Product Details, Cart (add/edit qty/total), Submit rental, My Rentals |
| **M4** | Search: text, voice, barcode scanner |
| **M5** | Owner: Dashboard, Categories, Equipment CRUD (price/qty), Mark returned, Date report |

## GitHub
Branch per member (`feature/firebase`, `feature/auth`, `feature/player`, `feature/search`, `feature/owner`) → Pull Request → review → merge to `main`.