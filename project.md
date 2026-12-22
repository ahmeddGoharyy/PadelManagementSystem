# Padel Equipment Rental & Management System
**Platform:** Android (Kotlin + XML) · **DB:** Firebase (Auth, Firestore, Storage)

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

## Task Split (who built it)
| Member | Part |
|---|---|
| **M1** | Firebase init, schema, models, security rules, sample data |
| **M2** | Project setup + GitHub repo, Splash, Login, Sign Up (birthdate calendar), Remember me, Forgot Password |
| **M3** | Player: Home, Categories, Product Details, Cart (add/edit qty/total), Submit rental, My Rentals |
| **M4** | Search: text, voice, barcode scanner |
| **M5** | Owner: Dashboard, Categories, Equipment CRUD (price/qty), Mark returned, Date report |

## Who explains what (for study and presentation)
This does not change who wrote the code; Git history shows that.

| Member | Kotlin files | Explains |
|---|---|---|
| **M1 Hagras** (9) | `FirebaseProvider`, `RentalTransactions`, `Category`, `Equipment`, `Rental`, `User`, `Constants`, `OwnerReportActivity`, `OwnerReportAdapter` | Firebase, shared data, rules, date report |
| **M2 Gohary** (8) | `SplashActivity`, `LoginActivity`, `SignUpActivity`, `ForgotPasswordActivity`, `AuthRepository`, `AuthUi`, `AuthValidator`, `SessionPrefs` | Login, sign-up, remember me, password reset |
| **M3 Karim** (9) | `ProductDetailsActivity`, `CartActivity`, `CartAdapter`, `MyRentalsActivity`, `RentalAdapter`, `Cart`, `CartRepository`, `PlayerRentalRepository`, `PlayerUi` | Product details, cart, my rentals |
| **M4 Mostafa** (8) | `SearchActivity`, `SearchFilter`, `SearchRepository`, `HomeActivity`, `CategoryAdapter`, `CategoryProductsActivity`, `EquipmentAdapter`, `CatalogRepository` | Search, home, category products |
| **M5 Ahmed Ayman** (9) | `OwnerDashboardActivity`, `OwnerCategoriesActivity`, `OwnerCategoryAdapter`, `OwnerEquipmentListActivity`, `OwnerEquipmentAdapter`, `AddEditEquipmentActivity`, `OwnerRepository`, `OwnerValidator`, `OwnerPhotoPicker` | Owner dashboard, categories, equipment |

Study prompts for each member: [docs/team-prompts.md](docs/team-prompts.md)

## GitHub
Branch per member (`feature/firebase`, `feature/auth`, `feature/player`, `feature/search`, `feature/owner`) → Pull Request → review → merge to `main`.